package com.grupo8.petshop.controller;

import com.grupo8.petshop.dto.entidades.ConfirmarPedidoRequest;
import com.grupo8.petshop.dto.entidades.ConfirmarPedidoResponse;
import com.grupo8.petshop.service.imp.ConfirmacionPedidoService;
import jakarta.validation.Valid;
import com.grupo8.petshop.service.imp.StripeWebhook;
import com.grupo8.petshop.repository.IPedidoRepository;
import com.grupo8.petshop.util.EstadoPago;
import org.springframework.web.server.ResponseStatusException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class ConfirmacionPedidoController {
    private final ConfirmacionPedidoService servicio;

    private final StripeWebhook webhook;
    private final IPedidoRepository pedidos;

    public record EstadoSesion(Long pedidoId, EstadoPago estadoPago) {}

    @GetMapping("/sessions/{id}")
    public EstadoSesion estado(@PathVariable String id, Authentication usuario) {
        var pedido = pedidos.findByStripeSessionIdAndUsuarioCorreo(id, usuario.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return new EstadoSesion(pedido.getPedidoId(), pedido.getEstadoPago());
    }

    @PostMapping("/webhook")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void evento(@RequestBody byte[] raw, @RequestHeader("Stripe-Signature") String firma) {
        webhook.recibir(raw, firma);
    }

    @PostMapping("/create-checkout-session")
    @ResponseStatus(HttpStatus.CREATED)
    public ConfirmarPedidoResponse confirmar(
            @RequestHeader("Idempotency-Key") UUID clave,
            @Valid @RequestBody ConfirmarPedidoRequest solicitud,
            Authentication autenticacion) {
        return servicio.confirmar(autenticacion.getName(), clave, solicitud);
    }
}
