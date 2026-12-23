package com.grupo8.petshop.dto.entidades;

import com.grupo8.petshop.util.EstadoPago;
import java.math.BigDecimal;

public record ConfirmarPedidoResponse(Long pedidoId, EstadoPago estadoPago, BigDecimal montoTotal, String sessionId, String url) {}
