package com.grupo8.petshop.security;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.grupo8.petshop.repository.IUsuarioRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;
import java.time.Instant;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class JwtFilter extends OncePerRequestFilter {
    private final IUsuarioRepository usuarios;

    @Value("${jwt.secret}")
    private String secret;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        autenticar(request.getHeader("Authorization"))
                .ifPresent(sesion -> SecurityContextHolder.getContext().setAuthentication(sesion.usuario()));
        filterChain.doFilter(request, response);
    }

    public Optional<Sesion> autenticar(String authHeader) {
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            try {
                String token = authHeader.substring(7);
                var verifier = JWT.require(Algorithm.HMAC256(secret)).build();
                var jwt = verifier.verify(token);

                Long usuarioId = jwt.getClaim("id").asLong();
                if (usuarioId != null && jwt.getExpiresAt() != null) {
                    return usuarios.findById(usuarioId)
                            .filter(usuario -> usuario.getCorreo().equals(jwt.getSubject()))
                            .filter(usuario -> !usuario.isDeleted() && Boolean.TRUE.equals(usuario.getVerificado()))
                            .map(usuario -> {
                                var authority = new SimpleGrantedAuthority("ROLE_" + usuario.getRol().name());
                                var authentication = new UsernamePasswordAuthenticationToken(
                                        usuario.getCorreo(), null, Collections.singletonList(authority));
                                return new Sesion(authentication, jwt.getExpiresAt().toInstant());
                            });
                }
            } catch (JWTVerificationException ignored) {
                // Las rutas protegidas resolverán esta solicitud como anónima.
            }
        }

        return Optional.empty();
    }

    public record Sesion(UsernamePasswordAuthenticationToken usuario, Instant expira) {}
}
