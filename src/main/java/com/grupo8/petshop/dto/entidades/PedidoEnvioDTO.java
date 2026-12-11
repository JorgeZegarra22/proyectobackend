package com.grupo8.petshop.dto.entidades;

import com.grupo8.petshop.util.EstadoPedido;

import java.time.LocalDateTime;
import java.util.List;

public record PedidoEnvioDTO(
        Long pedidoId, String nombreCliente, String correoCliente, LocalDateTime fechaRegistro,
        float total, EstadoPedido estadoPedido, String direccionEnvio, String numeroSeguimiento,
        Long repartidorId, List<DetalleEnvioDTO> items
) {
    public PedidoEnvioDTO(Long pedidoId, String nombreCliente, String correoCliente, LocalDateTime fechaRegistro,
                         float total, EstadoPedido estadoPedido, String direccionEnvio, String numeroSeguimiento,
                         Long repartidorId) {
        this(pedidoId, nombreCliente, correoCliente, fechaRegistro, total, estadoPedido,
                direccionEnvio, numeroSeguimiento, repartidorId, List.of());
    }

    public PedidoEnvioDTO conItems(List<DetalleEnvioDTO> items) {
        return new PedidoEnvioDTO(pedidoId, nombreCliente, correoCliente, fechaRegistro, total, estadoPedido,
                direccionEnvio, numeroSeguimiento, repartidorId, List.copyOf(items));
    }
}
