package com.grupo8.petshop;

import com.cloudinary.Cloudinary;
import com.cloudinary.Uploader;
import com.grupo8.petshop.service.imp.CloudinaryService;
import com.grupo8.petshop.service.imp.ImagenLocalService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Map;
import javax.imageio.ImageIO;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CloudinaryServiceTest {
    private static final byte[] WEBP_VALIDO =
            Base64.getDecoder().decode("UklGRhwAAABXRUJQVlA4TA8AAAAvAUAAAAcQ/Y/+ByKi/wEA");

    @Test
    void rechazaUnArchivoQueSuperaCincoMegabytesAntesDeSubirlo() {
        comprobarRechazo(new byte[5 * 1024 * 1024 + 1], HttpStatus.PAYLOAD_TOO_LARGE);
    }

    @Test
    void rechazaContenidoQueNoEsUnaImagenAunqueDeclareSerJpeg() {
        comprobarRechazo("no es una imagen".getBytes(StandardCharsets.UTF_8),
                HttpStatus.UNSUPPORTED_MEDIA_TYPE);
    }

    @Test
    void rechazaUnaFirmaPngSinContenidoDecodificable() {
        comprobarRechazo(new byte[] {(byte) 137, 80, 78, 71, 13, 10, 26, 10},
                HttpStatus.UNSUPPORTED_MEDIA_TYPE);
    }

    @Test
    void subeJpegPngYWebpValidos() throws Exception {
        Uploader uploader = mock(Uploader.class);
        when(uploader.upload(any(InputStream.class), any())).thenReturn(Map.of("secure_url", "https://example.invalid/imagen"));
        try (var cloud = mockConstruction(Cloudinary.class, (mock, context) -> when(mock.uploader()).thenReturn(uploader))) {
            CloudinaryService servicio = new CloudinaryService("test", "test", "test");
            for (String formato : new String[] {"jpeg", "png"}) {
                var contenido = new ByteArrayOutputStream();
                assertTrue(ImageIO.write(new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), formato, contenido));
                assertEquals("https://example.invalid/imagen", servicio.subirImagen(archivo(contenido.toByteArray())));
            }
            assertEquals("https://example.invalid/imagen", servicio.subirImagen(archivo(WEBP_VALIDO)));
            verify(uploader, times(3)).upload(any(InputStream.class), any());
        }
    }

    @Test
    void informaCredencialesFaltantesSinInvocarCloudinary() {
        try (var cloud = mockConstruction(Cloudinary.class)) {
            var servicio = new CloudinaryService("test", "", "test");
            var error = assertThrows(ResponseStatusException.class, () -> servicio.subirImagen(archivo(WEBP_VALIDO)));
            assertEquals(HttpStatus.SERVICE_UNAVAILABLE, error.getStatusCode());
            assertTrue(cloud.constructed().isEmpty());
        }
    }

    @Test
    void informaCaidaDelProveedorComo503() throws Exception {
        var uploader = mock(Uploader.class);
        when(uploader.upload(any(InputStream.class), any())).thenThrow(new RuntimeException("fallo de prueba"));
        try (var cloud = mockConstruction(Cloudinary.class, (mock, context) -> when(mock.uploader()).thenReturn(uploader))) {
            var servicio = new CloudinaryService("test", "test", "test");
            var error = assertThrows(ResponseStatusException.class, () -> servicio.subirImagen(archivo(WEBP_VALIDO)));
            assertEquals(HttpStatus.SERVICE_UNAVAILABLE, error.getStatusCode());
        }
    }

    @Test
    void guardaImagenLocalConNombreYTipoDetectados(@TempDir Path directorio) throws Exception {
        var servicio = new ImagenLocalService(true, directorio, "http://localhost:8080");
        String url = servicio.subirImagen(archivo(WEBP_VALIDO));
        assertTrue(url.startsWith("http://localhost:8080/imagen/local/"));
        String nombre = url.substring(url.lastIndexOf('/') + 1);
        var imagen = servicio.obtener(nombre);
        assertEquals(MediaType.parseMediaType("image/webp"), imagen.tipo());
        try (var contenido = imagen.contenido().getInputStream()) {
            assertArrayEquals(WEBP_VALIDO, contenido.readAllBytes());
        }
        var error = assertThrows(ResponseStatusException.class, () -> servicio.obtener("../secreto.png"));
        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
    }

    private static void comprobarRechazo(byte[] contenido, HttpStatus estado) {
        Uploader uploader = mock(Uploader.class);
        try (var cloud = mockConstruction(Cloudinary.class, (mock, context) -> when(mock.uploader()).thenReturn(uploader))) {
            CloudinaryService servicio = new CloudinaryService("test", "test", "test");
            var error = assertThrows(ResponseStatusException.class, () -> servicio.subirImagen(archivo(contenido)));
            assertEquals(estado, error.getStatusCode());
            verifyNoInteractions(uploader);
        }
    }

    private static MockMultipartFile archivo(byte[] contenido) {
        return new MockMultipartFile("file", "foto.jpg", "image/jpeg", contenido);
    }
}
