package com.grupo8.petshop.service.imp;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.grupo8.petshop.entity.HistorialInteraccion;
import com.grupo8.petshop.repository.*;
import com.grupo8.petshop.util.*;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.net.Webhook;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.TreeMap;

@Service
@RequiredArgsConstructor
public class StripeWebhook {
    private static final Set<String> EVENTOS = Set.of("checkout.session.completed",
            "checkout.session.async_payment_succeeded", "checkout.session.expired", "checkout.session.async_payment_failed");
    private final IPedidoRepository pedidos;
    private final IDetallePedidoRepository detalles;
    private final IHistorialInteraccionRepository historial;
    private final ILoteRepository lotes;
    private final IUsuarioRepository usuarios;
    private final NotificacionService avisos;
    private final ObjectMapper mapper;

    @Value("${stripe.webhook-secret}")
    private String firma;

    @Transactional
    public void recibir(byte[] cuerpo, String cabecera) {
        if (!firma.startsWith("whsec_")) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        JsonNode evento;
        try {
            if (!Webhook.Signature.verifyHeader(new String(cuerpo, StandardCharsets.UTF_8), cabecera, firma, 300)) {
                throw new IllegalArgumentException();
            }
            evento = mapper.readTree(cuerpo);
        } catch (SignatureVerificationException | IOException | RuntimeException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Firma o contenido de Stripe inválidos");
        }
        if (evento == null || evento.path("livemode").asBoolean(true)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        String tipo = evento.path("type").asText();
        if (!EVENTOS.contains(tipo)) return;
        var session = evento.path("data").path("object");
        if (!"payment".equals(session.path("mode").asText())) return;
        String id = session.path("id").asText();
        if (id.isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        // El bloqueo serializa tanto reenvíos como eventos distintos de la misma sesión.
        var pedido = pedidos.bloquearSesion(id).orElse(null);
        if (pedido == null || pedido.getEstadoPago() != EstadoPago.PENDIENTE) return;
        Long usuarioId = pedido.getUsuario().getUsuarioId();
        if (!(usuarioId + "-" + pedido.getClaveConfirmacion()).equals(session.path("client_reference_id").asText())
                || !"pen".equals(session.path("currency").asText())
                || pedido.getImporteCentimos() != session.path("amount_total").asLong(-1)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La sesión no coincide con el pedido");
        }

        if (tipo.endsWith(".expired") || tipo.endsWith(".async_payment_failed")) {
            if (!"unpaid".equals(session.path("payment_status").asText())) return;
            usuarios.sumarPuntos(usuarioId, pedido.getPuntosUtilizados());
            new TreeMap<>(pedido.getReservas()).forEach((lote, cantidad) -> {
                if (lotes.devolverReserva(lote, cantidad) != 1) throw new IllegalStateException("Lote perdido");
            });
            pedido.setEstadoPago(tipo.endsWith(".expired") ? EstadoPago.EXPIRADO : EstadoPago.FALLIDO);
            pedido.setEstadoPedido(EstadoPedido.CANCELADO);
        } else {
            if (!"paid".equals(session.path("payment_status").asText())) return;
            pedido.setEstadoPago(EstadoPago.PAGADO);
            pedido.setEstadoPedido(EstadoPedido.PAGADO);
            for (var linea : detalles.findByPedido(pedido)) {
                historial.save(HistorialInteraccion.builder().usuario(pedido.getUsuario())
                        .producto(linea.getProducto()).tipoInteraccion(TipoInteraccion.COMPRA)
                        .fecha(LocalDateTime.now()).build());
            }
            avisos.crearNotificacion(usuarioId, "#" + pedido.getPedidoId() + " · Pago confirmado.", pedido.getPedidoId());
        }
        pedido.getReservas().clear();
        pedido.setCheckoutUrl(null);
    }
}
