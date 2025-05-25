package com.grupo8.petshop.service.imp;

<<<<<<< HEAD
import com.grupo8.petshop.dto.entidades.PedidoDTO;
import com.grupo8.petshop.entity.DetallePedido;
import com.grupo8.petshop.entity.Mascota;
import com.grupo8.petshop.entity.Pedido;
import com.grupo8.petshop.entity.Usuario;
import com.grupo8.petshop.repository.IDetallePedidoRepository;
import com.grupo8.petshop.repository.IPedidoRepository;
import com.grupo8.petshop.repository.IUsuarioRepository;
=======
import com.grupo8.petshop.dto.entidades.*;
import com.grupo8.petshop.entity.*;
import com.grupo8.petshop.repository.*;
>>>>>>> origin/nombre-historia20
import com.grupo8.petshop.service.IPedidoService;
import com.grupo8.petshop.service.imp.NotificacionService;
import com.grupo8.petshop.util.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;



import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class PedidoService implements IPedidoService {

    private final IPedidoRepository pedidoRepository;
    private final PedidoRepositoryCustom pedidoRepositoryCustom;
    private final NotificacionService notificacionService;
    private final IUsuarioRepository usuarioRepository;

    @Autowired
<<<<<<< HEAD
    private IUsuarioRepository usuarioRepository;
    @Autowired
    private IDetallePedidoRepository detallePedidoRepository;
    @Autowired
    private PdfService pdfService;


    public PedidoService(IPedidoRepository pedidoRepository) {
=======
    public PedidoService(IPedidoRepository pedidoRepository,
                         PedidoRepositoryCustom pedidoRepositoryCustom,
                         NotificacionService notificacionService,
                         IUsuarioRepository usuarioRepository) {
>>>>>>> origin/nombre-historia20
        this.pedidoRepository = pedidoRepository;
        this.pedidoRepositoryCustom = pedidoRepositoryCustom;
        this.notificacionService = notificacionService;
        this.usuarioRepository = usuarioRepository;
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
        Pedido pedido = pedidoRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Pedido no encontrado"));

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

        Pedido pedidoActualizado = pedidoRepository.save(pedido);

        if (pedidoDTO.getEstadoPedido() != null && !pedidoDTO.getEstadoPedido().equals(estadoAnterior)) {
            notificarCambioEstado(pedidoActualizado, estadoAnterior);
        }
    }

    @Override
    public List<Pedido> searchByUsuario(Long usuarioId) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));
        return pedidoRepository.findByUsuario(usuario);
    }

    @Override
    public List<Pedido> obtenerPedidosDelUsuarioAutenticado() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String correoUsuario = authentication.getName();

        Usuario usuario = usuarioRepository.findByCorreo(correoUsuario)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        return pedidoRepository.findByUsuario(usuario);
    }


<<<<<<< HEAD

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
}
=======
    @Override
    public List<PedidoHistorialDTO> obtenerHistorialCompleto(Long usuarioId) {
        validarUsuario(usuarioId);
        List<Pedido> pedidos = pedidoRepositoryCustom.findByUsuarioIdWithDetails(usuarioId);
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

    private void validarUsuario(Long usuarioId) {
        if (!usuarioRepository.existsById(usuarioId)) {
            throw new RuntimeException("Usuario no encontrado");
        }
    }

    private List<PedidoHistorialDTO> convertirAHistorialDTO(List<Pedido> pedidos) {
        return pedidos.stream()
                .map(this::mapearADto)
                .collect(Collectors.toList());
    }
    @Transactional(readOnly = true)
    private PedidoHistorialDTO mapearADto(Pedido pedido) {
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
                .productos(convertirDetalles(pedido.getDetalles()))
                .build();
    }


    private List<PedidoHistorialDTO.DetalleProductoDTO> convertirDetalles(List<DetallePedido> detalles) {
        return detalles.stream()
                .map(d -> PedidoHistorialDTO.DetalleProductoDTO.builder()
                        .nombreProducto(d.getProducto().getNombre())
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
}
>>>>>>> origin/nombre-historia20
