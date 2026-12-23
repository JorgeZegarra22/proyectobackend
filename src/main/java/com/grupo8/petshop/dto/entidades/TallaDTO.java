package com.grupo8.petshop.dto.entidades;

import com.grupo8.petshop.entity.Talla;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TallaDTO {

    private Long tallaId;

    private String valor;

    public static TallaDTO desde(Talla entidad) {
        return entidad == null ? null : new TallaDTO(entidad.getTallaId(), entidad.getValor());
    }
}
