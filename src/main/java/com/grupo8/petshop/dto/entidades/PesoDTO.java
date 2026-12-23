package com.grupo8.petshop.dto.entidades;

import com.grupo8.petshop.entity.Peso;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PesoDTO {

    private Long pesoId;

    private String valor;

    public static PesoDTO desde(Peso entidad) {
        return entidad == null ? null : new PesoDTO(entidad.getPesoId(), entidad.getValor());
    }
}
