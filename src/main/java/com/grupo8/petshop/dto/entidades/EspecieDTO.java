package com.grupo8.petshop.dto.entidades;

import com.grupo8.petshop.entity.Especie;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EspecieDTO {

    private Long especieId;

    private String nombre;

    private String imagenUrl;

    private Float pesoPequeno;

    private Float pesoMediano;

    private Integer edadCachorro;

    private Integer edadAdulto;

    public static EspecieDTO desde(Especie entidad) {
        return entidad == null ? null : new EspecieDTO(
                entidad.getEspecieId(), entidad.getNombre(), entidad.getImagenUrl(),
                entidad.getPesoPequeno(), entidad.getPesoMediano(), entidad.getEdadCachorro(), entidad.getEdadAdulto());
    }
}
