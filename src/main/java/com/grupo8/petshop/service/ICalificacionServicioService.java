package com.grupo8.petshop.service;

import com.grupo8.petshop.dto.entidades.CalificacionServicioRequestDTO;
import com.grupo8.petshop.dto.entidades.CalificacionServicioResponseDTO;
import java.util.List;

public interface ICalificacionServicioService{
     void registrarCalificacion(CalificacionServicioRequestDTO dto);
     void editarCalificacion(Long id, CalificacionServicioRequestDTO dto) ;
    public List<CalificacionServicioResponseDTO> listarPorServicio(Long servicioId);
    public double obtenerPromedioPorServicio(Long servicioId);
    public boolean verificarPermisoCalificar(Long usuarioId, Long servicioId);
}
