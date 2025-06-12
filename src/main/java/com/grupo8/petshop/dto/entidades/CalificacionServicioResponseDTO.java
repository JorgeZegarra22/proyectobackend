package com.grupo8.petshop.dto.entidades;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CalificacionServicioResponseDTO {

    private Long calificacionServicioId;

    private Long usuarioId;

    private String nombreUsuario;

    private String imagenPerfil;

    private String comentario;

    private int calificacion;

    private LocalDateTime fechaRegistro;
}
