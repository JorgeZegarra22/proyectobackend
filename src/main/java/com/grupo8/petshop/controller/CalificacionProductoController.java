package com.grupo8.petshop.controller;

import com.grupo8.petshop.dto.entidades.CalificacionProductoDTO;
import com.grupo8.petshop.dto.entidades.PermisoCalificacionDTO;
import com.grupo8.petshop.service.imp.CalificacionProductoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/calificacionesProducto")
@RequiredArgsConstructor
public class CalificacionProductoController {
    private final CalificacionProductoService calificacionService;

    @PostMapping
    public ResponseEntity<CalificacionProductoDTO> registrarCalificacion(
            @RequestBody CalificacionProductoDTO dto) {
        CalificacionProductoDTO saved = calificacionService.registrarCalificacion(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @PutMapping("/{id}")
    public ResponseEntity<CalificacionProductoDTO> editarCalificacion(
            @PathVariable Long id, @RequestBody CalificacionProductoDTO dto) {
        CalificacionProductoDTO updated = calificacionService.editarCalificacion(id, dto);
        return ResponseEntity.ok(updated);
    }

    @GetMapping("/{productoId}")
    public ResponseEntity<List<CalificacionProductoDTO>> listarPorProducto(
            @PathVariable Long productoId) {
        List<CalificacionProductoDTO> calificaciones = calificacionService.listarPorProducto(productoId);
        return ResponseEntity.ok(calificaciones);
    }

    @GetMapping("/{productoId}/promedio")
    public ResponseEntity<Double> obtenerPromedioPorProducto(
            @PathVariable Long productoId) {
        Double promedio = calificacionService.obtenerPromedioPorProducto(productoId);
        return ResponseEntity.ok(promedio);
    }

    @GetMapping("/{usuarioId}/{productoId}")
    public ResponseEntity<PermisoCalificacionDTO> verificarPermisoCalificar(
            @PathVariable Long usuarioId, @PathVariable Long productoId) {
        PermisoCalificacionDTO permiso = calificacionService.verificarPermisoCalificar(usuarioId, productoId);
        return ResponseEntity.ok(permiso);
    }
}