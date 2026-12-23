package com.grupo8.petshop.controller;

import com.grupo8.petshop.dto.entidades.ImagenDTO;
import com.grupo8.petshop.entity.Imagen;
import com.grupo8.petshop.service.IImagenService;
import com.grupo8.petshop.service.imp.CloudinaryService;
import com.grupo8.petshop.service.imp.ImagenLocalService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/imagen")
@Slf4j
public class ImagenController {
    private final IImagenService imagenService;
    private final CloudinaryService cloudinaryService;
    private final ImagenLocalService imagenLocal;

    public ImagenController(IImagenService imagenService, CloudinaryService cloudinaryService,
                            ImagenLocalService imagenLocal) {
        this.imagenService = imagenService;
        this.cloudinaryService = cloudinaryService;
        this.imagenLocal = imagenLocal;
    }

    @PostMapping("/upload")
    public ResponseEntity<String> uploadImagen(@RequestParam("file") MultipartFile file) {
        try {
            String url = imagenLocal.estaActivo() ? imagenLocal.subirImagen(file) : cloudinaryService.subirImagen(file);
            return ResponseEntity.status(HttpStatus.CREATED).body(url);
        } catch (IOException e) {
            log.warn("Error de lectura o almacenamiento de imagen ({}).", e.getClass().getSimpleName());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "No se pudo guardar la imagen. Vuelve a intentarlo.");
        }
    }

    @GetMapping("/local/{nombre}")
    public ResponseEntity<Resource> obtenerImagenLocal(@PathVariable String nombre) {
        var archivo = imagenLocal.obtener(nombre);
        return ResponseEntity.ok().contentType(archivo.tipo()).body(archivo.contenido());
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ProblemDetail respuestaDeImagen(ResponseStatusException error) {
        return error.getBody();
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ProblemDetail archivoFaltante() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Selecciona una imagen para subir.");
    }

    @PostMapping
    public ResponseEntity<ImagenDTO> crearImagen(@RequestBody ImagenDTO imagenDTO) {
        Imagen imagenARetornar = imagenService.createImagen(imagenDTO);
        if (imagenARetornar == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        } else {
            return ResponseEntity.status(HttpStatus.CREATED).body(ImagenDTO.desde(imagenARetornar));
        }
    }

    @GetMapping
    public ResponseEntity<List<ImagenDTO>> traerTodos() {
        return ResponseEntity.ok(imagenService.searchAll().stream().map(ImagenDTO::desde).toList());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ImagenDTO> buscarImagenPorId(@PathVariable Long id) {
        Optional<Imagen> imagen = imagenService.searchForId(id);
        if (imagen.isPresent()) {
            return ResponseEntity.ok(ImagenDTO.desde(imagen.get()));
        } else {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<String> actualizarImagen(@PathVariable Long id, @RequestBody ImagenDTO imagenDTO) {
        try {
            imagenService.updateImagen(id, imagenDTO);
            return ResponseEntity.ok("{\"message\": \"Imagen modificada\"}");
        } catch (RuntimeException e) {
            return new ResponseEntity<>("{\"message\": \"" + e.getMessage() + "\"}", HttpStatus.NOT_FOUND);
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<String> borrarImagen(@PathVariable Long id) {
        Optional<Imagen> imagenOptional = imagenService.searchForId(id);
        if (imagenOptional.isPresent()) {
            imagenService.deleteImagen(id);
            return ResponseEntity.ok("{\"message\": \"imagen eliminada\"}");
        } else {
            return new ResponseEntity<>("{\"message\": \"imagen no encontrada\"}", HttpStatus.NOT_FOUND);
        }
    }
}
