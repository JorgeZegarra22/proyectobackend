package com.grupo8.petshop.service.imp;

import com.grupo8.petshop.dto.entidades.PedidoDTO;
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
    public void updatePedido(Long id, PedidoDTO pedidoDTO) {
        Optional<Pedido> pedidoOpt = pedidoRepository.findById(id);
        if (pedidoOpt.isEmpty()) {
            throw new RuntimeException("Pedido no encontrado");
        }

        Pedido pedido = pedidoOpt.get();

        ProgresoEntrega progresoAnterior = pedido.getProgresoEntrega();
        EstadoPedido estadoAnterior = pedido.getEstadoPedido();

        if (pedidoDTO.getEstadoPedido() != null) {
            pedido.setEstadoPedido(pedidoDTO.getEstadoPedido());
        }

        if (pedidoDTO.getProgresoEntrega() != null) {
            pedido.setProgresoEntrega(pedidoDTO.getProgresoEntrega());
        }

        if (pedidoDTO.getTiempoEstimadoEntrega() != null && !pedidoDTO.getTiempoEstimadoEntrega().isEmpty()) {
            pedido.setTiempoEstimadoEntrega(pedidoDTO.getTiempoEstimadoEntrega());
        }

        if (pedidoDTO.getFechaRegistro() != null) {
            pedido.setFechaRegistro(pedidoDTO.getFechaRegistro());
        }

        pedidoRepository.save(pedido);

        // Notificación por progreso de entrega EN_CAMINO
        if (progresoAnterior != ProgresoEntrega.EN_CAMINO &&
                pedido.getProgresoEntrega() == ProgresoEntrega.EN_CAMINO) {
            String mensaje = String.format(
                    "Tu pedido #%d está en camino. Tiempo estimado de entrega: %s",
                    pedido.getPedidoId(),
                    pedido.getTiempoEstimadoEntrega() != null ? pedido.getTiempoEstimadoEntrega() : "no especificado"
            );
            notificacionService.crearNotificacion(pedido.getUsuario().getUsuarioId(), mensaje, pedido.getPedidoId());
        }

        int puntosGanados = 0;

        // Lógica para cuando se completa el pedido
        if (pedido.getEstadoPedido() == EstadoPedido.COMPLETADO) {
            Optional<Usuario> usuarioOpt = usuarioRepository.findById(pedido.getUsuario().getUsuarioId());
            if (usuarioOpt.isEmpty()) {
                throw new RuntimeException("Usuario no encontrado");
            }

            Usuario usuario = usuarioOpt.get();
            puntosGanados = (int) pedido.getMontoTotal() / 10;
            usuario.setPuntos(usuario.getPuntos() + puntosGanados);
            usuarioRepository.save(usuario);
        }

        // Notificaciones por cambio de estado del pedido
        if (estadoAnterior != pedido.getEstadoPedido()) {
            String mensaje = switch (pedido.getEstadoPedido()) {
                case COMPLETADO -> String.format(
                        "Tu pedido #%d se ha completado exitosamente. ¡Gracias por tu compra! Has ganado %d puntos.",
                        pedido.getPedidoId(), puntosGanados
                );
                case CANCELADO -> String.format(
                        "Tu pedido #%d ha sido cancelado. Contáctanos si necesitas más información.",
                        pedido.getPedidoId()
                );
                default -> null;
            };
            if (mensaje != null) {
                notificacionService.crearNotificacion(pedido.getUsuario().getUsuarioId(), mensaje, pedido.getPedidoId());
            }
        }

        // Notificación por progreso de entrega ENTREGADO
        if (progresoAnterior != ProgresoEntrega.ENTREGADO &&
                pedido.getProgresoEntrega() == ProgresoEntrega.ENTREGADO) {
            String mensaje = String.format(
                    "Tu pedido #%d ha sido entregado. ¡Esperamos que lo disfrutes!",
                    pedido.getPedidoId()
            );
            notificacionService.crearNotificacion(pedido.getUsuario().getUsuarioId(), mensaje, pedido.getPedidoId());
        }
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
                .estadoPedido(pedido.getEstadoPedido())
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