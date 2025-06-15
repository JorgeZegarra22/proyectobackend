package com.grupo8.petshop.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "calificacion_producto")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CalificacionProducto {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @ManyToOne
    @JoinColumn(name = "producto_id", nullable = false)
    private Producto producto;

    private String comentario;

    @Column(nullable = false)
    @Min(1)
    @Max(5)
    private Integer calificacion;

    @Column(nullable = false, updatable = false)
    private LocalDateTime fecha;
}