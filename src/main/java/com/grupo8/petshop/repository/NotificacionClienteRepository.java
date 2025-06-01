package com.grupo8.petshop.repository;

import com.grupo8.petshop.entity.NotificacionCliente;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface NotificacionClienteRepository extends JpaRepository<NotificacionCliente, Long> {
    List<NotificacionCliente> findByUsuario_UsuarioIdOrderByFechaEnvioDesc(Long usuarioId);
    List<NotificacionCliente> findByUsuario_UsuarioIdAndLeidoFalse(Long usuarioId);
}