package com.grupo8.petshop.service.imp;

import com.grupo8.petshop.dto.utils.PagoRequestDTO;
import com.grupo8.petshop.dto.utils.PaymentFormDTO;
import com.grupo8.petshop.entity.*;
import com.grupo8.petshop.repository.*;
import com.grupo8.petshop.util.*;
import com.mercadopago.client.common.IdentificationRequest;
import com.mercadopago.client.payment.PaymentClient;
import com.mercadopago.client.payment.PaymentCreateRequest;
import com.mercadopago.client.payment.PaymentPayerRequest;
import com.mercadopago.client.preference.PreferenceClient;
import com.mercadopago.client.preference.PreferenceItemRequest;
import com.mercadopago.client.preference.PreferenceRequest;
import com.mercadopago.resources.payment.Payment;
import com.mercadopago.resources.preference.Preference;
import com.grupo8.petshop.dto.utils.CartItemDTO;
import jakarta.mail.internet.MimeMessage;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;


import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final IVarianteRepository varianteRepository;
    private final PreferenceClient preferenceClient;
    private final IUsuarioRepository usuarioRepository;
    private final ILoteRepository loteRepository;
    private final IPedidoRepository pedidoRepository;
    private final IDetallePedidoRepository detallePedidoRepository;
    private final IHistorialInteraccionRepository historialInteraccionRepository;
    private final JavaMailSender mailSender;
    private final PdfService pdfService;

    public String crearPreferencia(List<CartItemDTO> carrito) throws Exception {

        List<PreferenceItemRequest> items = carrito.stream().map(item -> {
            Variante variante = varianteRepository.findById(item.getVarianteId())
                    .orElseThrow(() -> new IllegalArgumentException("Variante no encontrada: " + item.getVarianteId()));

            return PreferenceItemRequest.builder()
                    .id(variante.getVarianteId().toString())
                    .title(variante.getProducto().getNombre() + " " + variante.getPeso() + " " + variante.getColor() + " " + variante.getTalla())
                    .quantity(item.getCantidad())
                    .unitPrice(BigDecimal.valueOf(variante.getPrecioOferta()))
                    .currencyId("PEN") // o "USD", según corresponda
                    .build();
        }).collect(Collectors.toList());

        PreferenceRequest preferenceRequest = PreferenceRequest.builder()
                .items(items)
                .build();

        Preference preference = preferenceClient.create(preferenceRequest);

        return preference.getId();
    }
    public String procesarPago(PaymentFormDTO request) throws Exception {
        PaymentClient client = new PaymentClient();

        PaymentCreateRequest paymentCreateRequest =
                PaymentCreateRequest.builder()
                        .transactionAmount(request.getTransaction_amount())
                        .token(request.getToken())
                        .installments(request.getInstallments())
                        .paymentMethodId(request.getPayment_method_id())
                        .issuerId(request.getIssuer_id()) // si es requerido
                        .payer(
                                PaymentPayerRequest.builder()
                                        .email(request.getPayer().getEmail())
                                        .identification(
                                                IdentificationRequest.builder()
                                                        .type(request.getPayer().getIdentification().getType())
                                                        .number(request.getPayer().getIdentification().getNumber())
                                                        .build())
                                        .build())
                        .build();

        Payment payment = client.create(paymentCreateRequest);

        return payment.getStatus(); // o lo que desees retornar
    }
    @Transactional
    public String procesarPedidoPago(PagoRequestDTO request) throws Exception {
        // 1. Validar monto
        float totalCalculado = 0f;
        for (CartItemDTO item : request.getCarrito()) {
            Variante variante = varianteRepository.findById(item.getVarianteId())
                    .orElseThrow(() -> new RuntimeException("Variante no encontrada"));
            totalCalculado += item.getCantidad() * variante.getPrecioOferta();
        }

        totalCalculado -= (float) (request.getPuntosUtilizados() * 0.5);

        if (Float.compare(totalCalculado, request.getMontoTotal()) != 0) {
            throw new RuntimeException("El monto total no coincide con el carrito");
        }

        // 2. Validar dirección o retiro
        if (request.getModoEntrega().equals("ENVIO") && (request.getDireccionEnvio() == null || request.getDireccionEnvio().isBlank())) {
            throw new RuntimeException("Debe ingresar dirección si seleccionó envío");
        }

        // 3. Procesar pago
        String estado = procesarPago(request.getPago());

        if (!"approved".equalsIgnoreCase(estado)) {
            throw new RuntimeException("Pago no aprobado. Estado: " + estado);
        }

        // 4. Registrar Pedido
        Usuario usuario = usuarioRepository.findById(request.getUsuarioId())
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));

        String metodoPagoMP = request.getPago().getPayment_method_id(); // ej. "visa", "master"
        MetodoPago metodo;

        if (metodoPagoMP.equalsIgnoreCase("visa") || metodoPagoMP.equalsIgnoreCase("master") || metodoPagoMP.equalsIgnoreCase("amex")) {
            metodo = MetodoPago.CREDITO;
        } else if (metodoPagoMP.equalsIgnoreCase("debvisa") || metodoPagoMP.equalsIgnoreCase("masterdebit")) {
            metodo = MetodoPago.DEBITO;
        } else {
            throw new RuntimeException("Método de pago no reconocido: " + metodoPagoMP);
        }

        Pedido pedido = Pedido.builder()
                .usuario(usuario)
                .fechaRegistro(LocalDateTime.now())
                .montoTotal(request.getMontoTotal())
                .direccionEnvio(request.getDireccionEnvio())
                .modoEntrega(ModoEntrega.valueOf(request.getModoEntrega()))
                .metodoPago(metodo)
                .estadoPedido(EstadoPedido.PENDIENTE)
                .progresoEntrega(ProgresoEntrega.EN_ESPERA)
                .tiempoEstimadoEntrega(null) // o lo que corresponda
                .puntosUtilizados(request.getPuntosUtilizados())
                .build();

        pedidoRepository.save(pedido);

        // 5. Registrar detalle y actualizar stock
        for (CartItemDTO item : request.getCarrito()) {
            Variante variante = varianteRepository.findById(item.getVarianteId())
                    .orElseThrow(() -> new RuntimeException("Variante no encontrada"));

            DetallePedido detalle = DetallePedido.builder()
                    .pedido(pedido)
                    .producto(variante.getProducto())
                    .variante(variante)
                    .cantidad(item.getCantidad())
                    .precioUnitario(variante.getPrecioOferta())
                    .subtotal(item.getCantidad() * variante.getPrecioOferta())
                    .build();

            detallePedidoRepository.save(detalle);

            HistorialInteraccion historialInteraccion = HistorialInteraccion.builder()
                    .tipoInteraccion(TipoInteraccion.COMPRA)
                    .fecha(LocalDateTime.now())
                    .producto(variante.getProducto())
                    .usuario(usuario)
                    .build();
            historialInteraccionRepository.save(historialInteraccion);

            int cantidadNecesaria = item.getCantidad();
            List<Lote> lotesWithVariante = loteRepository.findByVarianteAndIsDeletedFalse(variante);
            // Marcar todas las lotes asociadas como eliminadas lógicamente
            for (Lote lote : lotesWithVariante) {
                boolean noVence = lote.getFechaVencimiento() == null;
                boolean noHaVencido = noVence || lote.getFechaVencimiento().isAfter(LocalDate.now());

                if (noHaVencido && lote.getStock() > 0) {
                    if (cantidadNecesaria > lote.getStock()) {
                        cantidadNecesaria -= lote.getStock();
                        lote.setStock(0);
                    } else {
                        lote.setStock(lote.getStock() - cantidadNecesaria);
                        break;
                    }
                }
            }
            // Guardar los cambios en los lotes
            loteRepository.saveAll(lotesWithVariante);
        }
        usuario.setPuntos(usuario.getPuntos()- request.getPuntosUtilizados());
        usuario.setPuntos((int) (request.getMontoTotal()/5));
        usuarioRepository.save(usuario);

        enviarComprobantePorCorreo(pedido, usuario);

        return "Pago exitoso y pedido registrado con ID: " + pedido.getPedidoId();
    }

    @Async
    public void enviarComprobantePorCorreo(Pedido pedido, Usuario usuario) {
        try {
            List<DetallePedido> detalles = detallePedidoRepository.findByPedido(pedido);
            byte[] pdfBytes = pdfService.generarComprobantePDF(pedido, detalles);

            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true);
            helper.setTo(usuario.getCorreo());
            helper.setSubject("Comprobante de Pedido #" + pedido.getPedidoId());
            helper.setText("Gracias por su compra. Adjuntamos el comprobante.");
            helper.addAttachment("comprobante.pdf", new ByteArrayResource(pdfBytes));

            mailSender.send(message);

        } catch (Exception e) {
            // puedes loggear el error o enviarlo a algún sistema de alertas
            e.printStackTrace();
        }
    }

}
