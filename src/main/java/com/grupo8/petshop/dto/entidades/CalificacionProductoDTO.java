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
public class CalificacionProductoDTO {
    private Long id;
    private Long usuarioId;
    private Long productoId;
    private String comentario;
    private Integer calificacion;
    private LocalDateTime fecha;
    private String nombreUsuario;
}
