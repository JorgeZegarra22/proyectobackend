package com.grupo8.petshop.dto.entidades;

import com.grupo8.petshop.entity.Color;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ColorDTO {

    private Long colorId;

    private String valor;

    public static ColorDTO desde(Color entidad) {
        return entidad == null ? null : new ColorDTO(entidad.getColorId(), entidad.getValor());
    }
}
