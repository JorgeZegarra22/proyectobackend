package com.grupo8.petshop.security;

import com.grupo8.petshop.entity.Usuario;
import com.grupo8.petshop.repository.IPedidoRepository;
import com.grupo8.petshop.repository.IUsuarioRepository;
import com.grupo8.petshop.repository.NotificacionClienteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AccesoPropietario {
    private final IUsuarioRepository usuarios;
    private final IPedidoRepository pedidos;
    private final NotificacionClienteRepository notificaciones;

    public boolean usuario(Authentication autenticacion, Long usuarioId) {
        return usuarios.findByCorreo(autenticacion.getName())
                .filter(usuario -> !usuario.isDeleted())
                .map(Usuario::getUsuarioId)
                .filter(usuarioId::equals)
                .isPresent();
    }

    public boolean pedido(Authentication autenticacion, Long pedidoId) {
        return pedidos.findById(pedidoId)
                .map(pedido -> pedido.getUsuario().getUsuarioId())
                .filter(id -> usuario(autenticacion, id))
                .isPresent();
    }

    public boolean notificacion(Authentication autenticacion, Long notificacionId) {
        return notificaciones.findById(notificacionId)
                .map(notificacion -> notificacion.getUsuario().getUsuarioId())
                .filter(id -> usuario(autenticacion, id))
                .isPresent();
    }
}
