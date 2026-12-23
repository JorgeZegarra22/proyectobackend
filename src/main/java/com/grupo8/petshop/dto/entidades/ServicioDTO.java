package com.grupo8.petshop.dto.entidades;

import com.grupo8.petshop.entity.Servicio;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ServicioDTO {

    private Long servicioId;

    private String nombre;

    private String descripcion;

    private String imagenAntes;

    private String imagenDespues;

    private String horario;

    public static ServicioDTO desde(Servicio entidad) {
        return entidad == null ? null : new ServicioDTO(
                entidad.getServicioId(), entidad.getNombre(), entidad.getDescripcion(),
                entidad.getImagenAntes(), entidad.getImagenDespues(), entidad.getHorario());
    }
}
