package com.grupo8.petshop.service.imp;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class ImagenLocalService {
    private static final Map<String, MediaType> FORMATOS = Map.of(
            "jpeg", MediaType.IMAGE_JPEG,
            "png", MediaType.IMAGE_PNG,
            "webp", MediaType.parseMediaType("image/webp")
    );
    private static final Pattern NOMBRE_GENERADO =
            Pattern.compile("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.(jpeg|png|webp)");

    private final boolean activo;
    private final Path directorio;
    private final String urlBase;

    public ImagenLocalService(
            @Value("${petshop.imagenes.local.activo:false}") boolean activo,
            @Value("${petshop.imagenes.local.directorio:uploads}") Path directorio,
            @Value("${petshop.imagenes.local.url-base:http://localhost:8080}") String urlBase) {
        this.activo = activo;
        this.directorio = directorio.toAbsolutePath().normalize();
        this.urlBase = urlBase.replaceAll("/+$", "");
    }

    public boolean estaActivo() {
        return activo;
    }

    public String subirImagen(MultipartFile file) throws IOException {
        String nombre = UUID.randomUUID() + "." + ValidadorImagen.validar(file);
        Files.createDirectories(directorio);
        Path temporal = Files.createTempFile(directorio, "carga-", ".tmp");
        try (var contenido = file.getInputStream()) {
            Files.copy(contenido, temporal, StandardCopyOption.REPLACE_EXISTING);
            Files.move(temporal, directorio.resolve(nombre), StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(temporal);
        }
        return urlBase + "/imagen/local/" + nombre;
    }

    public Archivo obtener(String nombre) {
        var coincidencia = NOMBRE_GENERADO.matcher(nombre);
        if (!activo || !coincidencia.matches()) throw noEncontrada();

        Path archivo = directorio.resolve(nombre);
        if (!Files.isRegularFile(archivo, LinkOption.NOFOLLOW_LINKS)) throw noEncontrada();
        return new Archivo(new FileSystemResource(archivo), FORMATOS.get(coincidencia.group(1)));
    }

    private static ResponseStatusException noEncontrada() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Imagen no encontrada.");
    }

    public record Archivo(Resource contenido, MediaType tipo) {}
}
