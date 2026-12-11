package com.grupo8.petshop.service.imp;

import com.grupo8.petshop.dto.entidades.CalificacionProductoDTO;
import com.grupo8.petshop.dto.entidades.PermisoCalificacionDTO;
import com.grupo8.petshop.entity.CalificacionProducto;
import com.grupo8.petshop.entity.Producto;
import com.grupo8.petshop.entity.Usuario;
import com.grupo8.petshop.exception.BusinessException;
import com.grupo8.petshop.repository.CalificacionProductoRepository;
import com.grupo8.petshop.repository.IPedidoRepository;
import com.grupo8.petshop.repository.IProductoRepository;
import com.grupo8.petshop.repository.IUsuarioRepository;
import com.grupo8.petshop.util.EstadoPedido;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CalificacionProductoService {

    private final CalificacionProductoRepository calificacionRepository;
    private final IPedidoRepository pedidoRepository;
    private final IUsuarioRepository usuarioRepository;
    private final IProductoRepository productoRepository;

    public CalificacionProductoDTO registrarCalificacion(CalificacionProductoDTO dto) {
        // Verificar que el usuario existe
        Usuario usuario = usuarioRepository.findById(dto.getUsuarioId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));

        // Verificar que el producto existe
        Producto producto = productoRepository.findById(dto.getProductoId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado"));

        // Verificar que el usuario ha comprado el producto
        boolean haComprado = pedidoRepository.existsByUsuarioAndEstadoAndContieneProducto(
                usuario, java.util.List.of(EstadoPedido.COMPLETADO, EstadoPedido.ENTREGADO), producto);

        if (!haComprado) {
            throw new BusinessException("No puedes calificar un producto que no has comprado");
        }

        // Verificar que no ha calificado antes
        if (calificacionRepository.existsByUsuarioAndProducto(usuario, producto)) {
            throw new BusinessException("Ya has calificado este producto");
        }

        // Crear y guardar la calificación
        CalificacionProducto calificacion = new CalificacionProducto();
        calificacion.setUsuario(usuario);
        calificacion.setProducto(producto);
        calificacion.setComentario(dto.getComentario());
        calificacion.setCalificacion(dto.getCalificacion());
        calificacion.setFecha(LocalDateTime.now());

        CalificacionProducto saved = calificacionRepository.save(calificacion);
        usuario.setPuntos(usuario.getPuntos()+5);
        usuarioRepository.save(usuario);
        return convertToDTO(saved);
    }

    public CalificacionProductoDTO editarCalificacion(Long id, CalificacionProductoDTO dto) {
        CalificacionProducto calificacion = calificacionRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Calificación no encontrada"));

        calificacion.setComentario(dto.getComentario());
        calificacion.setCalificacion(dto.getCalificacion());

        CalificacionProducto updated = calificacionRepository.save(calificacion);
        return convertToDTO(updated);
    }

    public List<CalificacionProductoDTO> listarPorProducto(Long productoId) {
        Producto producto = productoRepository.findById(productoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado"));

        return calificacionRepository.findByProductoOrderByFechaDesc(producto)
                .stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    public Double obtenerPromedioPorProducto(Long productoId) {
        Producto producto = productoRepository.findById(productoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado"));

        return calificacionRepository.calcularPromedioCalificaciones(producto);
    }

    public PermisoCalificacionDTO verificarPermisoCalificar(Long usuarioId, Long productoId) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));

        Producto producto = productoRepository.findById(productoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado"));

        boolean puedeCalificar = pedidoRepository.existsByUsuarioAndEstadoAndContieneProducto(
                usuario, java.util.List.of(EstadoPedido.COMPLETADO, EstadoPedido.ENTREGADO), producto);

        boolean yaCalifico = calificacionRepository.existsByUsuarioAndProducto(usuario, producto);

        CalificacionProductoDTO calificacionExistente = null;
        if (yaCalifico) {
            calificacionExistente = calificacionRepository.findByUsuarioAndProducto(usuario, producto)
                    .map(this::convertToDTO)
                    .orElse(null);
        }

        return new PermisoCalificacionDTO(puedeCalificar, yaCalifico, calificacionExistente);
    }

    private CalificacionProductoDTO convertToDTO(CalificacionProducto calificacion) {
        CalificacionProductoDTO dto = new CalificacionProductoDTO();
        dto.setId(calificacion.getId());

        if (calificacion.getUsuario() != null) {
            dto.setUsuarioId(calificacion.getUsuario().getUsuarioId());

            if (calificacion.getUsuario().getNombre() != null) {
                dto.setNombreUsuario(calificacion.getUsuario().getNombre());
            }
        }

        if (calificacion.getProducto() != null) {
            dto.setProductoId(calificacion.getProducto().getProductoId());
        }

        dto.setComentario(calificacion.getComentario());
        dto.setCalificacion(calificacion.getCalificacion());
        dto.setFecha(calificacion.getFecha());

        return dto;
    }
}
