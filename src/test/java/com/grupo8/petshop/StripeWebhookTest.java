package com.grupo8.petshop;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.grupo8.petshop.entity.*;
import com.grupo8.petshop.repository.*;
import com.grupo8.petshop.service.imp.*;
import com.grupo8.petshop.util.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.time.Instant;
import java.util.*;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class StripeWebhookTest {
    private final IPedidoRepository pedidos = mock(IPedidoRepository.class);
    private final IDetallePedidoRepository detalles = mock(IDetallePedidoRepository.class);
    private final ILoteRepository lotes = mock(ILoteRepository.class);
    private final IUsuarioRepository usuarios = mock(IUsuarioRepository.class);
    private final NotificacionService avisos = mock(NotificacionService.class);
    private final StripeWebhook webhook = new StripeWebhook(pedidos, detalles, mock(IHistorialInteraccionRepository.class),
            lotes, usuarios, avisos, new ObjectMapper());
    private final String firma = "whsec_" + UUID.randomUUID();
    private final Pedido pedido = Pedido.builder().pedidoId(8L).usuario(Usuario.builder().usuarioId(1L).build())
            .estadoPago(EstadoPago.PENDIENTE).estadoPedido(EstadoPedido.PENDIENTE).claveConfirmacion("clave")
            .importeCentimos(1500L).puntosUtilizados(2).reservas(new HashMap<>(Map.of(3L, 4))).build();

    @BeforeEach
    void preparar() {
        ReflectionTestUtils.setField(webhook, "firma", firma);
        when(pedidos.bloquearSesion("sesion")).thenReturn(Optional.of(pedido));
    }

    private void enviar(String evento, String pago, long importe) throws Exception {
        String raw = """
            {"livemode":false,"type":"checkout.session.%s","data":{"object":{
            "mode":"payment","currency":"pen","amount_total":%d,"client_reference_id":"1-clave",
            "id":"sesion","payment_status":"%s"}}}
            """.formatted(evento, importe, pago);
        long t = Instant.now().getEpochSecond();
        var mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(firma.getBytes(UTF_8), "HmacSHA256"));
        String hash = HexFormat.of().formatHex(mac.doFinal((t + "." + raw).getBytes(UTF_8)));
        webhook.recibir(raw.getBytes(UTF_8), "t=" + t + ",v1=" + hash);
    }

    @Test void soloUnCumplimiento() throws Exception {
        enviar("completed", "paid", 1500);
        enviar("completed", "paid", 1500);
        enviar("async_payment_succeeded", "paid", 1500);
        assertEquals(EstadoPago.PAGADO, pedido.getEstadoPago());
        assertEquals(EstadoPedido.PAGADO, pedido.getEstadoPedido());
        verify(avisos).crearNotificacion(eq(1L), anyString(), eq(8L));
        verify(detalles).findByPedido(pedido);
        verifyNoInteractions(lotes);
    }

    @Test void pagoAsincrono() throws Exception {
        enviar("completed", "unpaid", 1500);
        assertEquals(EstadoPedido.PENDIENTE, pedido.getEstadoPedido());
        enviar("async_payment_succeeded", "paid", 1500);
        assertEquals(EstadoPedido.PAGADO, pedido.getEstadoPedido());
    }

    @Test void firmaIncorrecta() {
        var fallo = assertThrows(ResponseStatusException.class, () -> webhook.recibir(new byte[0], "t=0,v1=00"));
        assertEquals(400, fallo.getStatusCode().value());
        verifyNoInteractions(pedidos);
    }

    @Test void importeIncorrecto() {
        assertThrows(ResponseStatusException.class, () -> enviar("completed", "paid", 10));
        assertEquals(EstadoPago.PENDIENTE, pedido.getEstadoPago());
    }

    @Test void liberaUnaSolaVez() throws Exception {
        when(lotes.devolverReserva(3L, 4)).thenReturn(1);
        enviar("expired", "unpaid", 1500);
        enviar("expired", "unpaid", 1500);
        assertEquals(EstadoPedido.CANCELADO, pedido.getEstadoPedido());
        verify(usuarios).sumarPuntos(1L, 2);
        verify(lotes).devolverReserva(3L, 4);
    }
}
