package com.grupo8.petshop.controller;

import com.grupo8.petshop.entity.NotificacionCliente;
import com.grupo8.petshop.service.imp.NotificacionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/notificaciones")
@RequiredArgsConstructor
public class NotificacionController {

    private final NotificacionService notificacionService;

    @GetMapping("/usuario/{usuarioId}")
    @PreAuthorize("hasRole('ADMIN') or @accesoPropietario.usuario(authentication, #p0)")
    public ResponseEntity<List<NotificacionCliente>> obtenerPorUsuario(
            @PathVariable Long usuarioId) {
        return ResponseEntity.ok(
                notificacionService.obtenerNotificacionesPorUsuario(usuarioId)
        );
    }

    @PostMapping("/{notificacionId}/marcar-leida")
    @PreAuthorize("hasRole('ADMIN') or @accesoPropietario.notificacion(authentication, #p0)")
    public ResponseEntity<Void> marcarComoLeida(
            @PathVariable Long notificacionId) {
        notificacionService.marcarComoLeida(notificacionId);
        return ResponseEntity.noContent().build();
    }
}
