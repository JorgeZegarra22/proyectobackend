package com.grupo8.petshop.service.imp;

import org.springframework.http.HttpStatus;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import javax.imageio.ImageIO;
import javax.imageio.stream.FileCacheImageInputStream;
import java.io.IOException;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

final class ValidadorImagen {
    private static final long MAX_BYTES = 5L * 1024 * 1024;
    private static final long MAX_PIXELES = 20_000_000;
    private static final Set<String> FORMATOS = Set.of("jpeg", "png", "webp");

    private ValidadorImagen() {}

    static String validar(MultipartFile file) throws IOException {
        if (file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona una imagen para subir.");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "El archivo supera 5 MB.");
        }

        try (var contenido = file.getInputStream(); var imagen = new FileCacheImageInputStream(contenido, null)) {
            var lectores = ImageIO.getImageReaders(imagen);
            if (!lectores.hasNext()) throw formatoNoAdmitido();

            var lector = lectores.next();
            try {
                var formato = lector.getFormatName().toLowerCase(Locale.ROOT);
                if (!FORMATOS.contains(formato)) throw formatoNoAdmitido();

                var advertencia = new AtomicBoolean();
                lector.addIIOReadWarningListener((origen, mensaje) -> advertencia.set(true));
                lector.setInput(imagen, false, true);
                long pixeles = (long) lector.getWidth(0) * lector.getHeight(0);
                if (pixeles <= 0) throw formatoNoAdmitido();
                if (pixeles > MAX_PIXELES) {
                    throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "La imagen supera 20 megapíxeles.");
                }
                if (lector.read(0) == null || advertencia.get()) throw formatoNoAdmitido();
                return formato;
            } catch (IOException | IllegalArgumentException | IndexOutOfBoundsException error) {
                throw formatoNoAdmitido();
            } finally {
                lector.dispose();
            }
        }
    }

    private static ResponseStatusException formatoNoAdmitido() {
        return new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                "Se requiere una imagen JPEG, PNG o WebP válida.");
    }
}
