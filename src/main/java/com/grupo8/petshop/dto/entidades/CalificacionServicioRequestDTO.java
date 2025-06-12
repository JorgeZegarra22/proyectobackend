package com.grupo8.petshop.dto.entidades;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CalificacionServicioRequestDTO {

    private Long usuarioId;

    private Long servicioId;

    private String comentario;

    private int calificacion;
}
