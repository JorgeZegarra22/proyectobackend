package com.grupo8.petshop.controller;

import com.grupo8.petshop.dto.entidades.CalificacionServicioRequestDTO;
import com.grupo8.petshop.dto.entidades.CalificacionServicioResponseDTO;
import com.grupo8.petshop.service.ICalificacionServicioService;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/calificacionServicio")
public class CalificacionServicioController {

    private final ICalificacionServicioService calificacionServicioService;

    public CalificacionServicioController(ICalificacionServicioService calificacionServicioService) {
        this.calificacionServicioService = calificacionServicioService;
    }

    @PostMapping
    public ResponseEntity<?> registrar(@RequestBody CalificacionServicioRequestDTO dto) {
        try {
            calificacionServicioService.registrarCalificacion(dto);
            return ResponseEntity.status(HttpStatus.CREATED).body("{\"message\": \"Calificación registrada correctamente\"}");
        } catch (EntityNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("{\"message\": \"" + e.getMessage() + "\"}");
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("{\"message\": \"" + e.getMessage() + "\"}");
        }
    }

    @PutMapping("/{calificacionId}")
    public ResponseEntity<?> editar(@PathVariable Long calificacionId, @RequestBody CalificacionServicioRequestDTO dto) {
        try {
            calificacionServicioService.editarCalificacion(calificacionId, dto);
            return ResponseEntity.ok("{\"message\": \"Calificación actualizada\"}");
        } catch (EntityNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("{\"message\": \"" + e.getMessage() + "\"}");
        }
    }

    @GetMapping("/{servicioId}")
    public ResponseEntity<?> listar(@PathVariable Long servicioId) {
        try {
            List<CalificacionServicioResponseDTO> lista = calificacionServicioService.listarPorServicio(servicioId);
            return ResponseEntity.ok(lista);
        } catch (EntityNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("{\"message\": \"" + e.getMessage() + "\"}");
        }
    }

    @GetMapping("/{servicioId}/promedio")
    public ResponseEntity<Double> promedio(@PathVariable Long servicioId) {
        return ResponseEntity.ok(calificacionServicioService.obtenerPromedioPorServicio(servicioId));
    }

    @GetMapping("/{usuarioId}/{servicioId}")
    public ResponseEntity<?> yaCalifico(@PathVariable Long usuarioId, @PathVariable Long servicioId) {
        try {
            boolean yaCalifico = calificacionServicioService.verificarPermisoCalificar(usuarioId, servicioId);
            return ResponseEntity.ok(yaCalifico);
        } catch (EntityNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("{\"message\": \"" + e.getMessage() + "\"}");
        }
    }
}