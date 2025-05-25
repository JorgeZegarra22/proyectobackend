package com.grupo8.petshop.dto.entidades;

import com.grupo8.petshop.util.TipoNotificacion;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

@Getter
@Setter
public class NotificacionDTO {
    private Long notificacionId;
    private Long usuarioId;
    private Long pedidoId;
    private String mensaje;
    private TipoNotificacion tipo;
    private boolean leida;
    private LocalDateTime fechaEnvio;

    private String tiempoTranscurrido; // Ej: "Hace 5 minutos"
}