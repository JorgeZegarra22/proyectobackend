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
import java.util.Map;
import com.grupo8.petshop.util.EstadoPago;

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
    private MetodoPago metodoPago;

    @JsonIgnore
    @Column(name = "stripe_session_id", unique = true)
    private String stripeSessionId;

    @Enumerated(EnumType.STRING)
    @Column(length = 24)
    private EstadoPago estadoPago;

    @JsonIgnore
    @Column(columnDefinition = "TEXT")
    private String checkoutUrl;

    @JsonIgnore
    private Long importeCentimos;

    @JsonIgnore
    @Column(length = 64)
    private String solicitudHash;

    @JsonIgnore
    @ElementCollection
    @CollectionTable(name = "reserva_checkout", joinColumns = @JoinColumn(name = "pedido_id"))
    @MapKeyColumn(name = "lote_id")
    @Column(name = "unidades")
    private Map<Long, Integer> reservas;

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