package com.grupo8.petshop.service.imp;

import com.grupo8.petshop.dto.entidades.PedidoDTO;
import com.grupo8.petshop.dto.entidades.CambioEstadoPedido;
import com.grupo8.petshop.util.ModoEntrega;
import org.springframework.web.server.ResponseStatusException;
import com.grupo8.petshop.dto.entidades.PedidoHistorialDTO;
import com.grupo8.petshop.entity.DetallePedido;
import com.grupo8.petshop.entity.Imagen;
import com.grupo8.petshop.entity.Pedido;
import com.grupo8.petshop.entity.Usuario;
import com.grupo8.petshop.repository.IDetallePedidoRepository;
import com.grupo8.petshop.repository.IPedidoRepository;
import com.grupo8.petshop.repository.IUsuarioRepository;
import com.grupo8.petshop.repository.PedidoRepositoryCustom;
import com.grupo8.petshop.service.IPedidoService;
import com.grupo8.petshop.util.EstadoPedido;
import com.grupo8.petshop.util.ProgresoEntrega;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;


@Service
public class PedidoService implements IPedidoService {
    private final IPedidoRepository pedidoRepository;

    @Autowired
    private IUsuarioRepository usuarioRepository;

    @Autowired
    private PedidoRepositoryCustom pedidoRepositoryCustom;
    @Autowired
    private NotificacionService notificacionService;
    @Autowired
    private IDetallePedidoRepository detallePedidoRepository;
    @Autowired
    private PdfService pdfService;

    @Autowired
    private UbicacionEntregaService ubicaciones;


    public PedidoService(IPedidoRepository pedidoRepository) {
        this.pedidoRepository = pedidoRepository;
    }

    @Override
    public Optional<Pedido> searchForId(Long id) {
        return pedidoRepository.findById(id);
    }

    @Override
    public List<Pedido> searchAll() {
        return pedidoRepository.findAll();
    }



    @Override
    @Transactional
    public void updatePedido(Long id, PedidoDTO pedidoDTO) {
        var pedido = bloquear(id);
        if (pedidoDTO.getTiempoEstimadoEntrega() != null && !pedidoDTO.getTiempoEstimadoEntrega().isBlank()) {
            pedido.setTiempoEstimadoEntrega(pedidoDTO.getTiempoEstimadoEntrega());
        }
        if (pedidoDTO.getFechaRegistro() != null) {
            pedido.setFechaRegistro(pedidoDTO.getFechaRegistro());
        }
        if (pedidoDTO.getEstadoPedido() != null || pedidoDTO.getProgresoEntrega() != null) {
            var estado = pedidoDTO.getEstadoPedido() != null ? pedidoDTO.getEstadoPedido() : pedido.getEstadoPedido();
            var destino = EstadoPedido.actual(estado, pedidoDTO.getProgresoEntrega());
            aplicarEstado(pedido, destino, null, SecurityContextHolder.getContext().getAuthentication().getName());
        }
    }

    @Transactional
    public void cambiarEstado(Long id, CambioEstadoPedido cambio, String operador) {
        if (cambio.estadoPedido() == EstadoPedido.EN_PROGRESO || cambio.estadoPedido() == EstadoPedido.COMPLETADO) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona un estado de seguimiento vigente.");
        }
        aplicarEstado(bloquear(id), cambio.estadoPedido(), cambio.numeroSeguimiento(), operador);
    }

    private Pedido bloquear(Long id) {
        return pedidoRepository.bloquearPorId(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pedido no encontrado."));
    }

    private void aplicarEstado(Pedido pedido, EstadoPedido destino, String seguimiento, String operador) {
        var anterior = EstadoPedido.actual(pedido.getEstadoPedido(), pedido.getProgresoEntrega());
        if (destino == EstadoPedido.PAGADO || pedido.getEstadoPago() == com.grupo8.petshop.util.EstadoPago.PENDIENTE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Solo Stripe puede confirmar o cerrar este pago.");
        }
        if (anterior != destino && !transicionValida(anterior, destino, pedido.getModoEntrega())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El pedido cambió o la transición no está permitida.");
        }
        if (seguimiento != null && destino != EstadoPedido.EN_CAMINO) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El código de seguimiento se registra al despachar.");
        }
        if (destino == EstadoPedido.EN_CAMINO) {
            if (pedido.getRepartidorId() == null) {
                var responsable = usuarioRepository.findByCorreo(operador).orElseThrow(
                        () -> new ResponseStatusException(HttpStatus.FORBIDDEN, "No se encontró al operador."));
                pedido.setRepartidorId(responsable.getUsuarioId());
            }
            if (seguimiento != null) pedido.setNumeroSeguimiento(seguimiento.isBlank() ? null : seguimiento.strip());
        }
        if (anterior == EstadoPedido.EN_CAMINO && anterior != destino) ubicaciones.finalizar(pedido);

        pedido.setEstadoPedido(destino);
        pedido.setProgresoEntrega(switch (destino) {
            case EN_CAMINO -> ProgresoEntrega.EN_CAMINO;
            case ENTREGADO -> ProgresoEntrega.ENTREGADO;
            default -> ProgresoEntrega.EN_ESPERA;
        });
        if (anterior == destino) return;

        String texto = switch (destino) {
            case PAGADO -> "El pago de tu pedido fue registrado.";
            case EN_PREPARACION -> "Tu pedido se está preparando.";
            case EN_CAMINO -> "Tu pedido ya está en camino.";
            case ENTREGADO -> {
                int puntos = (int) pedido.getMontoTotal() / 10;
                usuarioRepository.sumarPuntos(pedido.getUsuario().getUsuarioId(), puntos);
                yield "Tu pedido fue entregado. Ganaste " + puntos + " puntos.";
            }
            case CANCELADO -> "Tu pedido fue cancelado. Contáctanos si necesitas más información.";
            default -> null;
        };
        if (texto != null) {
            notificacionService.crearNotificacion(pedido.getUsuario().getUsuarioId(),
                    "#" + pedido.getPedidoId() + " · " + texto, pedido.getPedidoId());
        }
    }

    private boolean transicionValida(EstadoPedido actual, EstadoPedido destino, ModoEntrega modo) {
        if (actual == EstadoPedido.ENTREGADO || actual == EstadoPedido.CANCELADO) return false;
        if (destino == EstadoPedido.CANCELADO) return true;
        return switch (actual) {
            case PENDIENTE -> destino == EstadoPedido.EN_PREPARACION;
            case PAGADO -> destino == EstadoPedido.EN_PREPARACION || (modo == ModoEntrega.ENVIO && destino == EstadoPedido.EN_CAMINO);
            case EN_PREPARACION -> modo == ModoEntrega.ENVIO ? destino == EstadoPedido.EN_CAMINO : destino == EstadoPedido.ENTREGADO;
            case EN_CAMINO -> destino == EstadoPedido.ENTREGADO;
            default -> false;
        };
    }


    @Override
    public List<Pedido> searchByUsuario(Long usuarioId) {
        Optional<Usuario> usuarioOpt = usuarioRepository.findById(usuarioId);
        if (usuarioOpt.isEmpty()) {
            throw new RuntimeException("Usuario no encontrado");
        }

        Usuario usuario = usuarioOpt.get();
        return pedidoRepository.findByUsuario(usuario);
    }

    @Override
    public List<Pedido> obtenerPedidosDelUsuarioAutenticado() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String correoUsuario = authentication.getName(); // el 'correo' fue puesto como subject en el token

        Usuario usuario = usuarioRepository.findByCorreo(correoUsuario)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        return pedidoRepository.findByUsuario(usuario);
    }



    @Override
    public ResponseEntity<byte[]> generarComprobantePDFResponse(Long pedidoId) {
        Pedido pedido = pedidoRepository.findById(pedidoId)
                .orElseThrow(() -> new RuntimeException("Pedido no encontrado"));

        List<DetallePedido> detalles = detallePedidoRepository.findByPedido(pedido);
        if (pedido.getEstadoPago() != null && pedido.getEstadoPago() != com.grupo8.petshop.util.EstadoPago.PAGADO) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El pago aún no está confirmado");
        }
        byte[] pdfBytes = pdfService.generarComprobantePDF(pedido, detalles);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDispositionFormData("attachment", "comprobante_" + pedidoId + ".pdf");

        return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
    }

    private void validarUsuario(Long usuarioId) {
        if (!usuarioRepository.existsById(usuarioId)) {
            throw new RuntimeException("Usuario no encontrado");
        }
    }

    @Transactional(readOnly = true)
    private PedidoHistorialDTO mapearADto(Pedido pedido) {
        List<DetallePedido> detalles = pedidoRepositoryCustom.findDetallesByPedidoId(pedido.getPedidoId());
        return PedidoHistorialDTO.builder()
                .pedidoId(pedido.getPedidoId())
                .codigoPedido("PED-" + pedido.getPedidoId())
                .fechaRegistro(pedido.getFechaRegistro())
                .nombreCliente(pedido.getUsuario().getNombre())
                .direccionEnvio(pedido.getDireccionEnvio())
                .modoEntrega(pedido.getModoEntrega())
                .montoTotal(pedido.getMontoTotal())
                .metodoPago(pedido.getMetodoPago())
                .estadoPago(pedido.getEstadoPago())
                .estadoPedido(EstadoPedido.actual(pedido.getEstadoPedido(), pedido.getProgresoEntrega()))
                .numeroSeguimiento(pedido.getNumeroSeguimiento())
                .repartidorAsignado(pedido.getRepartidorId() != null)
                .tiempoEstimadoEntrega(pedido.getTiempoEstimadoEntrega())
                .progresoEntrega(pedido.getProgresoEntrega())
                .puntosUtilizados(pedido.getPuntosUtilizados())
                .productos(convertirDetalles(detalles))
                .build();
    }


    private List<PedidoHistorialDTO.DetalleProductoDTO> convertirDetalles(List<DetallePedido> detalles) {
        return detalles.stream()
                .map(d -> PedidoHistorialDTO.DetalleProductoDTO.builder()
                        .nombreProducto(d.getProducto().getNombre())
                        .imagenProducto(d.getVariante().getImagenes().stream()
                                .map(Imagen::getImagenUrl)
                                .findFirst()
                                .orElse(""))
                        .cantidad(d.getCantidad())
                        .precioUnitario(d.getPrecioUnitario())
                        .subtotal(d.getSubtotal())
                        .build())
                .collect(Collectors.toList());
    }

    private void notificarCambioEstado(Pedido pedido, EstadoPedido estadoAnterior) {
        String mensaje = String.format(
                "Estado de tu pedido #%s cambiado de %s a %s",
                pedido.getPedidoId(),
                estadoAnterior,
                pedido.getEstadoPedido()
        );
        notificacionService.crearNotificacion(
                pedido.getUsuario().getUsuarioId(),
                mensaje,
                pedido.getPedidoId()
        );
    }

    private List<PedidoHistorialDTO> convertirAHistorialDTO(List<Pedido> pedidos) {
        return pedidos.stream()
                .map(this::mapearADto)
                .collect(Collectors.toList());
    }

    @Override
    public List<PedidoHistorialDTO> obtenerHistorialCompleto(Long usuarioId) {
        validarUsuario(usuarioId);
        List<Pedido> pedidos = pedidoRepositoryCustom.findByUsuarioId(usuarioId);
        return convertirAHistorialDTO(pedidos);
    }

    @Override
    public List<PedidoHistorialDTO> filtrarPedidos(Long usuarioId, EstadoPedido estado,
                                                   LocalDateTime fechaInicio, LocalDateTime fechaFin) {
        validarUsuario(usuarioId);
        List<Pedido> pedidos = pedidoRepositoryCustom.findByUsuarioIdAndFilters(
                usuarioId, estado, fechaInicio, fechaFin);
        return convertirAHistorialDTO(pedidos);
    }

    @Override
    public PedidoHistorialDTO obtenerDetallePedido(Long pedidoId) {
        Pedido pedido = pedidoRepository.findById(pedidoId)
                .orElseThrow(() -> new RuntimeException("Pedido no encontrado"));
        return mapearADto(pedido);
    }


}