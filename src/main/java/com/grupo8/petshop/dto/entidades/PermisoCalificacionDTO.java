package com.grupo8.petshop.dto.entidades;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PermisoCalificacionDTO {
    private boolean puedeCalificar;
    private boolean yaCalifico;
    private CalificacionProductoDTO calificacionExistente;
}