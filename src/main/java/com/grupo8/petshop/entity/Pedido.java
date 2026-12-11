package com.grupo8.petshop.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.grupo8.petshop.util.EstadoPedido;
import com.grupo8.petshop.util.MetodoPago;
import com.grupo8.petshop.util.ModoEntrega;
import com.grupo8.petshop.util.ProgresoEntrega;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "PEDIDO", uniqueConstraints = @UniqueConstraint(
        name = "uk_pedido_usuario_clave", columnNames = {"usuario_id", "clave_confirmacion"}))
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Pedido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long pedidoId;

    @ManyToOne
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @JsonIgnore
    @Column(name = "clave_confirmacion", length = 36)
    private String claveConfirmacion;

    @Column(nullable = false)
    private LocalDateTime fechaRegistro;

    @Column(nullable = false)
    private float montoTotal;

    @Column
    private String direccionEnvio;

    @Enumerated(EnumType.STRING)
    private ModoEntrega modoEntrega; // ENVIO, RETIRO

    @Enumerated(EnumType.STRING)
    private MetodoPago metodoPago; // DEBITO, CREDITO, etc.

    @Enumerated(EnumType.STRING)
    private EstadoPedido estadoPedido;

    private String tiempoEstimadoEntrega;

    @Column(length = 80)
    private String numeroSeguimiento;

    @JsonIgnore
    private Long repartidorId;

    @JsonIgnore
    private Double latitudEntrega;

    @JsonIgnore
    private Double longitudEntrega;

    @JsonIgnore
    private java.time.Instant ubicacionActualizada;

    @JsonIgnore
    private boolean ubicacionSimulada;

    @Enumerated(EnumType.STRING)
    private ProgresoEntrega progresoEntrega; // EN_ESPERA, EN_CAMINO, ENTREGADO

    @Column(nullable = false)
    private int puntosUtilizados = 0;
}