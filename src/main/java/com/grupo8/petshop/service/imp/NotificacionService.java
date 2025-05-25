package com.grupo8.petshop.service.imp;

import com.grupo8.petshop.entity.NotificacionCliente;
import com.grupo8.petshop.entity.Pedido;
import com.grupo8.petshop.entity.Usuario;
import com.grupo8.petshop.repository.NotificacionClienteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificacionService {

    private final NotificacionClienteRepository notificacionRepository;
    @Transactional(readOnly = true)
    public List<NotificacionCliente> obtenerNotificacionesPorUsuario(Long usuarioId) {
        return notificacionRepository.findByUsuario_UsuarioIdOrderByFechaEnvioDesc(usuarioId);
    }
    @Transactional
    public void crearNotificacion(Long usuarioId, String mensaje, Long pedidoId) {
        NotificacionCliente notificacion = new NotificacionCliente();

        notificacion.setUsuario(Usuario.builder().usuarioId(usuarioId).build());

        if(pedidoId != null) {
            notificacion.setPedido(Pedido.builder().pedidoId(pedidoId).build());
        }

        notificacion.setMensaje(mensaje);
        notificacion.setLeido(false);
        notificacion.setFechaEnvio(LocalDateTime.now());

        notificacionRepository.save(notificacion);
    }

    @Transactional
    public void marcarComoLeida(Long notificacionId) {
        NotificacionCliente notificacion = notificacionRepository.findById(notificacionId)
                .orElseThrow(() -> new RuntimeException("Notificación no encontrada"));
        notificacion.setLeido(true);
        notificacionRepository.save(notificacion);
    }
}