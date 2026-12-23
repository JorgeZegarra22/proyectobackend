package com.grupo8.petshop.dto.entidades;

import com.grupo8.petshop.util.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PedidoHistorialDTO {
    private Long pedidoId;
    private String codigoPedido;
    private LocalDateTime fechaRegistro;
    private String nombreCliente;
    private String direccionEnvio;
    private ModoEntrega modoEntrega;
    private Float montoTotal;
    private MetodoPago metodoPago;
    private EstadoPago estadoPago;
    private EstadoPedido estadoPedido;
    private String tiempoEstimadoEntrega;
    private String numeroSeguimiento;
    private boolean repartidorAsignado;
    private ProgresoEntrega progresoEntrega;
    private int puntosUtilizados;
    private List<DetalleProductoDTO> productos;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DetalleProductoDTO {
        private String nombreProducto;
        private String imagenProducto;
        private Integer cantidad;
        private float precioUnitario;
        private float subtotal;
    }
}