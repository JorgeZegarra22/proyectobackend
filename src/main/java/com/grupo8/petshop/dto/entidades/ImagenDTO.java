package com.grupo8.petshop.dto.entidades;

import com.grupo8.petshop.entity.Imagen;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ImagenDTO {

    private Long imagenId;

    private String imagenUrl;

    public static ImagenDTO desde(Imagen entidad) {
        return entidad == null ? null : new ImagenDTO(entidad.getImagenId(), entidad.getImagenUrl());
    }
}
