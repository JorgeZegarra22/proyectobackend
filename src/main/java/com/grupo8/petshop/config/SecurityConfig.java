package com.grupo8.petshop.config;

import com.grupo8.petshop.security.CustomUserDetailsService;
import com.grupo8.petshop.security.JwtFilter;
import jakarta.servlet.DispatcherType;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.security.servlet.PathRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtFilter jwtFilter;
    private final CustomUserDetailsService userDetailsService;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        String[] catalogo = {
                "/producto/**", "/variante/**", "/categoria/**", "/marca/**", "/especie/**",
                "/etiqueta/**", "/imagen/**", "/peso/**", "/servicio/**", "/talla/**"
        };

        return http
                .cors(Customizer.withDefaults())
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(errors -> errors.authenticationEntryPoint(
                        new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.POST,
                                "/auth/login", "/auth/register", "/auth/verificar", "/auth/refresh").permitAll()
                        .requestMatchers(PathRequest.toStaticResources().atCommonLocations()).permitAll()

                        // Las excepciones privadas se evalúan antes de los patrones públicos.
                        .requestMatchers(HttpMethod.GET, "/variante/stock-bajo").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, catalogo).permitAll()
                        .requestMatchers(HttpMethod.GET,
                                "/recomendaciones/populares", "/recomendaciones/home",
                                "/calificacionProducto/*", "/calificacionProducto/*/promedio",
                                "/calificacionServicio/*", "/calificacionServicio/*/promedio").permitAll()
                        .requestMatchers(HttpMethod.POST, "/imagen/upload").hasAnyRole("ADMIN", "VENDEDOR")
                        .requestMatchers(catalogo).hasRole("ADMIN")

                        .requestMatchers(HttpMethod.GET, "/ws/seguimiento").permitAll()
                        .requestMatchers(HttpMethod.PUT, "/pedido/*/estado", "/pedido/*/ubicacion").hasAnyRole("ADMIN", "VENDEDOR")
                        .requestMatchers(HttpMethod.GET, "/pedido/*/ubicacion").hasAnyRole("ADMIN", "VENDEDOR", "CLIENTE")
                        .requestMatchers(HttpMethod.POST, "/api/payments/webhook").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/payments/create-checkout-session").hasRole("CLIENTE")
                        .requestMatchers(HttpMethod.GET, "/api/payments/sessions/*").hasRole("CLIENTE")
                        .requestMatchers(HttpMethod.GET, "/pedido/mis-pedidos").hasAnyRole("ADMIN", "CLIENTE")
                        .requestMatchers(HttpMethod.GET, "/pedido/historial/**", "/pedido/comprobante/**")
                                .hasAnyRole("ADMIN", "CLIENTE", "VENDEDOR")
                        .requestMatchers(HttpMethod.GET, "/pedido/**").hasAnyRole("ADMIN", "VENDEDOR")
                        .requestMatchers("/pedido/**", "/compra/**", "/lote/**", "/inventario/**", "/reportes/**")
                                .hasRole("ADMIN")

                        .requestMatchers("/usuario/perfil", "/usuario/perfil/puntos").authenticated()
                        .requestMatchers("/usuario/favorito/**").hasAnyRole("ADMIN", "CLIENTE")
                        .requestMatchers("/usuario/**").hasAnyRole("ADMIN", "VENDEDOR")
                        .requestMatchers("/color/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/raza/**").hasAnyRole("ADMIN", "CLIENTE")
                        .requestMatchers("/raza/**").hasRole("ADMIN")

                        .requestMatchers(HttpMethod.POST, "/historial").hasAnyRole("ADMIN", "CLIENTE")
                        .requestMatchers(HttpMethod.GET, "/historial/mi-historial").hasAnyRole("ADMIN", "CLIENTE")
                        .requestMatchers("/historial/**").hasRole("ADMIN")
                        .requestMatchers("/mascota/**", "/notificaciones/**", "/recomendaciones/mascota/**")
                                .hasAnyRole("ADMIN", "CLIENTE")
                        .requestMatchers("/recomendaciones/top", "/recomendaciones/generar",
                                "/calificacionProducto/**", "/calificacionServicio/**").hasAnyRole("ADMIN", "CLIENTE")
                        .anyRequest().hasRole("ADMIN")
                )
                .userDetailsService(userDetailsService)
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}

