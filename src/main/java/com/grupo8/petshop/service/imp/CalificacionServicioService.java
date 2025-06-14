package com.grupo8.petshop.service.imp;

import com.grupo8.petshop.dto.entidades.CalificacionServicioRequestDTO;
import com.grupo8.petshop.dto.entidades.CalificacionServicioResponseDTO;
import com.grupo8.petshop.entity.CalificacionServicio;
import com.grupo8.petshop.entity.Servicio;
import com.grupo8.petshop.entity.Usuario;
import com.grupo8.petshop.repository.ICalificacionServicioRepository;
import com.grupo8.petshop.repository.IServicioRepository;
import com.grupo8.petshop.repository.IUsuarioRepository;
import com.grupo8.petshop.service.ICalificacionServicioService;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class CalificacionServicioService implements ICalificacionServicioService {

    @Autowired
    private ICalificacionServicioRepository repository;

    @Autowired
    private IUsuarioRepository usuarioRepository;

    @Autowired
    private IServicioRepository servicioRepository;

    public void registrarCalificacion(CalificacionServicioRequestDTO dto) {


        Usuario usuario = usuarioRepository.findById(dto.getUsuarioId())
                .orElseThrow(() -> new EntityNotFoundException("Usuario no encontrado"));

        Servicio servicio = servicioRepository.findById(dto.getServicioId())
                .orElseThrow(() -> new EntityNotFoundException("Servicio no encontrado"));

        if (repository.findByUsuarioAndServicio(usuario, servicio).isPresent()) {
            throw new IllegalArgumentException("Ya calificaste este servicio.");
        }

        CalificacionServicio calificacion = new CalificacionServicio();
        calificacion.setUsuario(usuario);
        calificacion.setServicio(servicio);
        calificacion.setComentario(dto.getComentario());
        calificacion.setCalificacion(dto.getCalificacion());
        calificacion.setFechaRegistro(LocalDateTime.now());

        usuario.setPuntos(usuario.getPuntos()+5);
        usuarioRepository.save(usuario);
        repository.save(calificacion);
    }

    public void editarCalificacion(Long id, CalificacionServicioRequestDTO dto) {
        CalificacionServicio calificacion = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Calificación no encontrada"));

        calificacion.setComentario(dto.getComentario());
        calificacion.setCalificacion(dto.getCalificacion());
        repository.save(calificacion);
    }

    public List<CalificacionServicioResponseDTO> listarPorServicio(Long servicioId) {
        Servicio servicio = servicioRepository.findById(servicioId)
                .orElseThrow(() -> new EntityNotFoundException("Servicio no encontrado"));
        return repository.findByServicioOrderByFechaRegistroDesc(servicio).stream().map(c -> {
            CalificacionServicioResponseDTO dto = new CalificacionServicioResponseDTO();
            dto.setCalificacionServicioId(c.getCalificacionServicioId());
            dto.setUsuarioId(c.getUsuario().getUsuarioId());
            dto.setNombreUsuario(c.getUsuario().getNombre());
            dto.setImagenPerfil(c.getUsuario().getImagenPerfil());
            dto.setComentario(c.getComentario());
            dto.setCalificacion(c.getCalificacion());
            dto.setFechaRegistro(c.getFechaRegistro());
            return dto;
        }).toList();
    }

    public double obtenerPromedioPorServicio(Long servicioId) {
        return repository.obtenerPromedioPorServicio(servicioId) != null
                ? repository.obtenerPromedioPorServicio(servicioId) : 0.0;
    }

    public boolean verificarPermisoCalificar(Long usuarioId, Long servicioId) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new EntityNotFoundException("Usuario no encontrado"));

        Servicio servicio = servicioRepository.findById(servicioId)
                .orElseThrow(() -> new EntityNotFoundException("Servicio no encontrado"));

        return repository.findByUsuarioAndServicio(usuario, servicio).isPresent();
    }
}

