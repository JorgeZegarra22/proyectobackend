package com.grupo8.petshop.service.imp;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.List;

@Service
@Slf4j
public class CloudinaryService {
    private final Cloudinary cloudinary;

    public CloudinaryService(
            @Value("${cloudinary.cloud_name}") String cloudName,
            @Value("${cloudinary.api_key}") String apiKey,
            @Value("${cloudinary.api_secret}") String apiSecret) {
        cloudinary = StringUtils.hasText(cloudName) && StringUtils.hasText(apiKey) && StringUtils.hasText(apiSecret)
                ? new Cloudinary(ObjectUtils.asMap("cloud_name", cloudName, "api_key", apiKey,
                        "api_secret", apiSecret, "secure", true))
                : null;
    }

    public String subirImagen(MultipartFile file) throws IOException {
        ValidadorImagen.validar(file);
        if (cloudinary == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Cloudinary requiere CLOUD_NAME, CLOUD_KEY y CLOUD_SECRET.");
        }
        try (var contenido = file.getInputStream()) {
            var resultado = cloudinary.uploader().upload(contenido, ObjectUtils.asMap(
                    "resource_type", "image",
                    "allowed_formats", List.of("jpg", "jpeg", "png", "webp")
            ));
            if (resultado.get("secure_url") instanceof String url && !url.isBlank()) {
                return url;
            }
            log.warn("Cloudinary respondió sin URL de imagen.");
        } catch (IOException | RuntimeException error) {
            log.warn("Cloudinary rechazó la carga de imagen ({}).", error.getClass().getSimpleName());
        }
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "No se pudo subir la imagen a Cloudinary. Vuelve a intentarlo.");
    }
}
