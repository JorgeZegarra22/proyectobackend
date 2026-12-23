package com.grupo8.petshop.service.imp;

import com.grupo8.petshop.entity.DetallePedido;
import com.stripe.StripeClient;
import com.stripe.exception.StripeException;
import com.stripe.model.checkout.Session;
import com.stripe.net.RequestOptions;
import com.stripe.param.checkout.SessionCreateParams;
import com.stripe.param.checkout.SessionCreateParams.LineItem;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

@Service
public class StripeCheckout {
    private final StripeClient cliente;
    private final String web;
    private final boolean firmaConfigurada;

    public StripeCheckout(@Value("${stripe.secret-key}") String key,
                          @Value("${stripe.webhook-secret}") String firma,
                          @Value("${stripe.frontend-url}") String web) {
        this.web = web.replaceAll("/+$", "");
        firmaConfigurada = firma.startsWith("whsec_");
        cliente = (key.startsWith("sk_test_") || key.startsWith("rk_test_"))
                ? StripeClient.builder().setApiKey(key).setConnectTimeout(3000)
                    .setReadTimeout(8000).setMaxNetworkRetries(0).build() : null;
    }

    public void verificarConfiguracion() {
        if (cliente == null || !firmaConfigurada) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Stripe de prueba sin configurar");
        }
    }

    public Session crear(String referencia, List<DetallePedido> lineas, long descuento) {
        var params = SessionCreateParams.builder()
                .setMode(SessionCreateParams.Mode.PAYMENT)
                .setClientReferenceId(referencia)
                .setSuccessUrl(web + "/pago/exito?session_id={CHECKOUT_SESSION_ID}")
                .setCancelUrl(web + "/pago/cancelado?session_id={CHECKOUT_SESSION_ID}");
        for (var linea : lineas) {
            long precio = new BigDecimal(Float.toString(linea.getPrecioUnitario())).movePointRight(2).longValueExact();
            long bruto = precio * linea.getCantidad();
            long aplicado = Math.min(descuento, bruto);
            descuento -= aplicado;
            // Una línea agrupada si el descuento no es divisible entre las unidades.
            boolean agrupar = aplicado % linea.getCantidad() != 0;
            long cantidad = agrupar ? 1 : linea.getCantidad();
            String nombre = (agrupar ? linea.getCantidad() + " × " : "") + linea.getProducto().getNombre();
            params.addLineItem(LineItem.builder().setQuantity(cantidad)
                    .setPriceData(LineItem.PriceData.builder().setCurrency("pen")
                            .setUnitAmount((bruto - aplicado) / cantidad)
                            .setProductData(LineItem.PriceData.ProductData.builder().setName(nombre).build())
                            .build()).build());
        }
        try {
            return cliente.v1().checkout().sessions().create(params.build(),
                    RequestOptions.builder().setIdempotencyKey("petpatas-" + referencia).build());
        } catch (StripeException ex) {
            org.slf4j.LoggerFactory.getLogger(StripeCheckout.class)
                    .warn("Stripe Checkout: status={}, código={}, request={}", ex.getStatusCode(), ex.getCode(), ex.getRequestId());
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Stripe no pudo iniciar el pago");
        }
    }
}
