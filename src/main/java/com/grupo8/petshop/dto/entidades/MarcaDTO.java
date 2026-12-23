package com.grupo8.petshop.dto.entidades;

import com.grupo8.petshop.entity.Marca;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class MarcaDTO {

    private Long marcaId;

    private String nombre;

    private String imagenUrl;

    public static MarcaDTO desde(Marca entidad) {
        return entidad == null ? null : new MarcaDTO(entidad.getMarcaId(), entidad.getNombre(), entidad.getImagenUrl());
    }
}
