package com.grupo8.petshop.service.imp;

import com.grupo8.petshop.dto.auth.LoginRequest;
import com.grupo8.petshop.dto.auth.LoginResponse;
import com.grupo8.petshop.dto.auth.RegisterRequest;
import com.grupo8.petshop.dto.auth.VerificationRequest;
import com.grupo8.petshop.entity.Usuario;
import com.grupo8.petshop.repository.IUsuarioRepository;
import com.grupo8.petshop.security.JwtUtil;
import com.grupo8.petshop.service.IAuthService;
import com.grupo8.petshop.util.Rol;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.HtmlUtils;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.mail.javamail.MimeMessageHelper;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.sql.SQLException;
import java.util.Locale;
import org.springframework.scheduling.annotation.Async;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService implements IAuthService {
    private static final SecureRandom CODIGOS = new SecureRandom();

    private final IUsuarioRepository IUsuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JavaMailSender mailSender;
    private final JwtUtil jwtUtil;

    @Transactional
    public void register(RegisterRequest request) {
        String correo = request.getCorreo().strip().toLowerCase(Locale.ROOT);
        String contrasena = request.getContrasena();
        if (contrasena.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La contraseña supera el tamaño permitido.");
        }

        Usuario usuario = IUsuarioRepository.findByCorreo(correo).orElse(null);
        if (usuario == null) {
            usuario = Usuario.builder()
                    .nombre(request.getNombre().strip())
                    .correo(correo)
                    .contrasena(passwordEncoder.encode(contrasena))
                    .rol(Rol.CLIENTE)
                    .verificado(false)
                    .isDeleted(false)
                    .puntos(0)
                    .build();
        } else if (Boolean.TRUE.equals(usuario.getVerificado()) || usuario.isDeleted()
                || usuario.getRol() != Rol.CLIENTE || !passwordEncoder.matches(contrasena, usuario.getContrasena())) {
            throw correoRegistrado();
        }

        if (usuario.getCodigoVerificacion() == null) {
            usuario.setCodigoVerificacion(String.format(Locale.ROOT, "%06d", CODIGOS.nextInt(1_000_000)));
        }
        try {
            IUsuarioRepository.saveAndFlush(usuario);
        } catch (DataIntegrityViolationException error) {
            Throwable causa = NestedExceptionUtils.getMostSpecificCause(error);
            if (causa instanceof SQLException sql
                    && (sql.getErrorCode() == 1062 || "23505".equals(sql.getSQLState()))) {
                throw correoRegistrado();
            }
            throw error;
        }
        enviarCodigo(usuario, usuario.getCodigoVerificacion());
    }

    private static ResponseStatusException correoRegistrado() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "El correo ya está registrado.");
    }

    public LoginResponse login(LoginRequest request) {
        Usuario usuario = IUsuarioRepository.findByCorreo(request.getCorreo())
                .filter(actual -> !actual.isDeleted())
                .orElseThrow(() -> new RuntimeException("Credenciales inválidas"));

        if (!passwordEncoder.matches(request.getContrasena(), usuario.getContrasena()))
            throw new RuntimeException("Credenciales inválidas");

        if (!usuario.getVerificado())
            throw new RuntimeException("Cuenta no verificada");

        String accessToken = jwtUtil.generateAccessToken(usuario.getUsuarioId(), usuario.getNombre(), usuario.getCorreo(), usuario.getRol().toString(), usuario.getImagenPerfil());
        String refreshToken = jwtUtil.generateRefreshToken(usuario.getCorreo(), usuario);

        // Opcional: guardar refreshToken en la DB
        usuario.setRefreshToken(refreshToken);
        IUsuarioRepository.save(usuario);

        return new LoginResponse(accessToken, refreshToken);
    }

    public void verificar(VerificationRequest request) {
        Usuario usuario = IUsuarioRepository.findByCorreo(request.getCorreo())
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        if (usuario.getCodigoVerificacion() == null || !usuario.getCodigoVerificacion().equals(request.getCodigo())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El código es incorrecto o ya se utilizó.");
        }

        usuario.setVerificado(true);
        usuario.setCodigoVerificacion(null);
        IUsuarioRepository.save(usuario);
    }

    public LoginResponse refreshToken(String refreshToken) {
        String correo = jwtUtil.getCorreo(refreshToken);

        Usuario usuario = IUsuarioRepository.findByCorreo(correo)
                .filter(actual -> !actual.isDeleted() && Boolean.TRUE.equals(actual.getVerificado()))
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        // Verificar si el refresh token es válido
        if (!refreshToken.equals(usuario.getRefreshToken())) {
            throw new RuntimeException("Refresh token inválido o expirado");
        }

        // Verificar si ha expirado el refresh token
        if (jwtUtil.isRefreshTokenExpired(usuario)) {
            throw new RuntimeException("Refresh token ha expirado");
        }

        String newAccessToken = jwtUtil.generateAccessToken(
                usuario.getUsuarioId(),
                usuario.getNombre(),
                usuario.getCorreo(),
                usuario.getRol().toString(),
                usuario.getImagenPerfil()
        );

        return new LoginResponse(newAccessToken, refreshToken);
    }

    @Async
    public void enviarCorreo(Usuario usuario, String codigo) {
        enviarCodigo(usuario, codigo);
    }

    private void enviarCodigo(Usuario usuario, String codigo) {
        try {
            MimeMessage mensaje = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mensaje, true, "UTF-8");
            helper.setTo(usuario.getCorreo());
            helper.setSubject("Código de verificación");

            String contenidoHtml = "<div style=\"font-family: Arial, sans-serif; color: #333;\">"
                    + "<img src=\"cid:petpatas\" alt=\"PetPatas\" width=\"210\" style=\"max-width:100%;height:auto;margin-bottom:20px;\"/>"
                    + "<h2>Código de verificación</h2>"
                    + "<p>Hola " + HtmlUtils.htmlEscape(usuario.getNombre()) + ",</p>"
                    + "<p>Gracias por registrarte en <strong>PetPatas</strong>. Para completar tu proceso de verificación e iniciar sesión, por favor utiliza el siguiente código:</p>"
                    + "<p style=\"font-size: 24px; font-weight: bold; color: #4CAF50;\">" + codigo + "</p>"
                    + "<p>Si no solicitaste este código, por favor ignora este correo.</p>"
                    + "<p>¡Gracias por confiar en nosotros!</p>"
                    + "</div>";

            helper.setText(contenidoHtml, true); // 'true' indica que es HTML

            helper.addInline("petpatas", new ClassPathResource("petpatas-logo.png"), "image/png");
            mailSender.send(mensaje);
        } catch (MessagingException | MailException error) {
            log.warn("No se pudo enviar el código de verificación ({})", error.getClass().getSimpleName());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "No pudimos enviar el correo de verificación. Vuelve a intentarlo en unos minutos.");
        }
    }
}

