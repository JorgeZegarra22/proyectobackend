package com.grupo8.petshop.config;

import com.grupo8.petshop.repository.IPedidoRepository;
import com.grupo8.petshop.security.JwtFilter;
import com.grupo8.petshop.util.EstadoPedido;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

@Configuration
@EnableWebSocketMessageBroker
@RequiredArgsConstructor
public class SeguimientoWebSocketConfig implements WebSocketMessageBrokerConfigurer {
    private static final Pattern UBICACION = Pattern.compile("/topic/pedido/([1-9][0-9]{0,18})/ubicacion");
    private final Map<String, Instant> expiraciones = new ConcurrentHashMap<>();
    private final JwtFilter jwt;
    private final IPedidoRepository pedidos;

    @Value("${petshop.frontend.origin:http://localhost:5173}")
    private String origen;

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws/seguimiento").setAllowedOrigins(origen);
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic");
        registry.setPreservePublishOrder(true);
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registry) {
        registry.interceptors(new ChannelInterceptor() {
            @Override
            public Message<?> preSend(Message<?> mensaje, MessageChannel channel) {
                var trama = MessageHeaderAccessor.getAccessor(mensaje, StompHeaderAccessor.class);
                if (trama == null || trama.getCommand() == null) return mensaje;
                switch (trama.getCommand()) {
                    case CONNECT, STOMP -> {
                        var sesion = jwt.autenticar(trama.getFirstNativeHeader("Authorization"))
                                .orElseThrow(() -> new AccessDeniedException("Sesión requerida."));
                        trama.setUser(sesion.usuario());
                        expiraciones.put(trama.getSessionId(), sesion.expira());
                    }
                    case SUBSCRIBE -> autorizarSuscripcion(trama);
                    case UNSUBSCRIBE, DISCONNECT -> { }
                    default -> throw new AccessDeniedException("Operación STOMP no permitida.");
                }
                return mensaje;
            }
        });
    }

    @Override
    public void configureClientOutboundChannel(ChannelRegistration registry) {
        registry.interceptors(new ChannelInterceptor() {
            @Override
            public Message<?> preSend(Message<?> mensaje, MessageChannel channel) {
                var destino = SimpMessageHeaderAccessor.getDestination(mensaje.getHeaders());
                var sesion = SimpMessageHeaderAccessor.getSessionId(mensaje.getHeaders());
                if (destino != null && destino.startsWith("/topic/") && !vigente(sesion)) return null;
                return mensaje;
            }
        });
    }

    private void autorizarSuscripcion(StompHeaderAccessor trama) {
        String destino = trama.getDestination();
        var usuario = trama.getUser();
        if (destino == null || usuario == null || !vigente(trama.getSessionId())) {
            throw new AccessDeniedException("Suscripción no permitida.");
        }
        var coincidencia = UBICACION.matcher(destino);
        if (!coincidencia.matches()) throw new AccessDeniedException("Suscripción no permitida.");
        long pedidoId;
        try {
            pedidoId = Long.parseLong(coincidencia.group(1));
        } catch (NumberFormatException fallo) {
            throw new AccessDeniedException("Suscripción no permitida.");
        }
        if (!pedidos.existsByPedidoIdAndUsuarioCorreoAndEstadoPedidoAndRepartidorIdIsNotNull(
                pedidoId, usuario.getName(), EstadoPedido.EN_CAMINO)) {
            throw new AccessDeniedException("Suscripción no permitida.");
        }
    }

    private boolean vigente(String sesion) {
        var expira = sesion == null ? null : expiraciones.get(sesion);
        return expira != null && expira.isAfter(Instant.now());
    }

    @EventListener
    public void eliminarSesion(SessionDisconnectEvent evento) {
        expiraciones.remove(evento.getSessionId());
    }
}
