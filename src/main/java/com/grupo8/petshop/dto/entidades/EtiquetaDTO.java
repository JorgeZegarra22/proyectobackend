package com.grupo8.petshop.dto.entidades;

import com.grupo8.petshop.entity.Etiqueta;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EtiquetaDTO {

    private Long etiquetaId;

    private String nombre;

    public static EtiquetaDTO desde(Etiqueta entidad) {
        return entidad == null ? null : new EtiquetaDTO(entidad.getEtiquetaId(), entidad.getNombre());
    }
}
