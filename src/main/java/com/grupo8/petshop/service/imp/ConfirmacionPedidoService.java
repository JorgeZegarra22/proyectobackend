package com.grupo8.petshop.service.imp;

import com.grupo8.petshop.dto.entidades.ConfirmarPedidoRequest;
import com.grupo8.petshop.dto.entidades.ConfirmarPedidoResponse;
import com.grupo8.petshop.entity.DetallePedido;
import com.grupo8.petshop.util.EstadoPago;
import com.grupo8.petshop.util.MetodoPago;
import java.util.Map;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.security.MessageDigest;
import com.grupo8.petshop.entity.Lote;
import com.grupo8.petshop.entity.Pedido;
import com.grupo8.petshop.entity.Usuario;
import com.grupo8.petshop.entity.Variante;
import com.grupo8.petshop.repository.IDetallePedidoRepository;
import com.grupo8.petshop.repository.ILoteRepository;
import com.grupo8.petshop.repository.IPedidoRepository;
import com.grupo8.petshop.repository.IUsuarioRepository;
import com.grupo8.petshop.repository.IVarianteRepository;
import com.grupo8.petshop.util.EstadoPedido;
import com.grupo8.petshop.util.ModoEntrega;
import com.grupo8.petshop.util.ProgresoEntrega;
import com.grupo8.petshop.util.Rol;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.TreeMap;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ConfirmacionPedidoService {
    private static final BigDecimal VALOR_PUNTO = new BigDecimal("0.50");

    private final IUsuarioRepository usuarios;
    private final IVarianteRepository variantes;
    private final ILoteRepository lotes;
    private final IPedidoRepository pedidos;
    private final IDetallePedidoRepository detalles;
    private final StripeCheckout stripe;

    @Transactional
    public ConfirmarPedidoResponse confirmar(String correo, UUID clave, ConfirmarPedidoRequest solicitud) {
        Usuario usuario = usuarios.buscarActivoParaConfirmar(correo)
                .filter(actual -> actual.getRol() == Rol.CLIENTE)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN));
        stripe.verificarConfiguracion();
        String hash = huella(solicitud);
        var anterior = pedidos.findByUsuarioAndClaveConfirmacion(usuario, clave.toString());
        if (anterior.isPresent()) {
            Pedido pedido = anterior.get();
            if (!hash.equals(pedido.getSolicitudHash()) || pedido.getEstadoPago() != EstadoPago.PENDIENTE) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Solicitud ya cerrada o modificada");
            }
            return respuesta(pedido);
        }

        String direccion = direccionPara(solicitud);
        int puntos = solicitud.puntosUtilizados();
        if (puntos > usuario.getPuntos()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Saldo de puntos insuficiente");
        }

        LocalDateTime ahora = LocalDateTime.now();
        var cantidades = new TreeMap<Long, Long>();
        for (var item : solicitud.carrito()) {
            cantidades.merge(item.varianteId(), (long) item.cantidad(), Long::sum);
        }

        var reservas = new TreeMap<Long, Integer>();
        var lineas = new ArrayList<DetallePedido>();
        BigDecimal subtotal = BigDecimal.ZERO;
        for (var entrada : cantidades.entrySet()) {
            Long varianteId = entrada.getKey();
            Variante variante = variantes.findById(varianteId)
                    .filter(actual -> !actual.isDeleted() && !actual.getProducto().isDeleted())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Variante no disponible"));
            var disponibles = lotes.bloquearDisponibles(varianteId, ahora.toLocalDate());
            long solicitada = entrada.getValue();
            if (solicitada > Integer.MAX_VALUE || disponibles.stream().mapToLong(Lote::getStock).sum() < solicitada) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Stock insuficiente para la variante " + varianteId);
            }

            int cantidad = (int) solicitada;
            BigDecimal precio = importe(variante.getPrecioOferta());
            BigDecimal importeLinea = precio.multiply(BigDecimal.valueOf(cantidad));
            subtotal = subtotal.add(importeLinea);
            lineas.add(DetallePedido.builder()
                    .producto(variante.getProducto())
                    .variante(variante)
                    .cantidad(cantidad)
                    .precioUnitario(precio.floatValue())
                    .subtotal(importeLinea.floatValue())
                    .build());
            descontar(disponibles, cantidad, reservas);
        }

        BigDecimal descuento = VALOR_PUNTO.multiply(BigDecimal.valueOf(puntos));
        if (descuento.compareTo(subtotal) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El descuento supera el subtotal");
        }
        BigDecimal total = subtotal.subtract(descuento);
        if (total.signum() <= 0 || total.compareTo(new BigDecimal("999999.99")) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El total debe admitir el pago en línea");
        }
        long centimos = total.movePointRight(2).longValueExact();
        var sesion = stripe.crear(usuario.getUsuarioId() + "-" + clave, lineas, descuento.movePointRight(2).longValueExact());
        if (!Long.valueOf(centimos).equals(sesion.getAmountTotal()) || sesion.getUrl() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Sesión de Stripe inconsistente");
        }
        Pedido pedido = pedidos.save(Pedido.builder()
                .metodoPago(MetodoPago.STRIPE)
                .estadoPago(EstadoPago.PENDIENTE)
                .stripeSessionId(sesion.getId())
                .checkoutUrl(sesion.getUrl())
                .solicitudHash(hash)
                .reservas(reservas)
                .importeCentimos(centimos)
                .usuario(usuario)
                .claveConfirmacion(clave.toString())
                .fechaRegistro(ahora)
                .montoTotal(total.floatValue())
                .direccionEnvio(direccion)
                .modoEntrega(solicitud.modoEntrega())
                .estadoPedido(EstadoPedido.PENDIENTE)
                .progresoEntrega(ProgresoEntrega.EN_ESPERA)
                .puntosUtilizados(puntos)
                .build());

        for (DetallePedido linea : lineas) {
            linea.setPedido(pedido);
        }
        detalles.saveAll(lineas);
        usuario.setPuntos(usuario.getPuntos() - puntos);
        return respuesta(pedido);
    }

    private static ConfirmarPedidoResponse respuesta(Pedido pedido) {
        return new ConfirmarPedidoResponse(pedido.getPedidoId(), pedido.getEstadoPago(),
                BigDecimal.valueOf(pedido.getImporteCentimos(), 2), pedido.getStripeSessionId(), pedido.getCheckoutUrl());
    }

    private static String huella(ConfirmarPedidoRequest solicitud) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(solicitud.toString().getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String direccionPara(ConfirmarPedidoRequest solicitud) {
        if (solicitud.modoEntrega() == ModoEntrega.RETIRO) {
            return null;
        }
        String direccion = solicitud.direccionEnvio();
        if (direccion == null || direccion.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Se requiere dirección para el envío");
        }
        return direccion.strip();
    }

    private static BigDecimal importe(float valor) {
        return new BigDecimal(Float.toString(valor)).setScale(2, RoundingMode.HALF_UP);
    }

    private static void descontar(List<Lote> disponibles, int cantidad, Map<Long, Integer> reservas) {
        var ordenados = disponibles.stream().sorted(Comparator
                .comparing(Lote::getFechaVencimiento, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(Lote::getLoteId)).toList();
        int restante = cantidad;
        for (Lote lote : ordenados) {
            int unidades = Math.min(restante, lote.getStock());
            reservas.put(lote.getLoteId(), unidades);
            lote.setStock(lote.getStock() - unidades);
            restante -= unidades;
            if (restante == 0) {
                break;
            }
        }
    }
}
