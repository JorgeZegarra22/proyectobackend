package com.grupo8.petshop.dto.entidades;

import com.grupo8.petshop.util.ModoEntrega;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.List;

public record ConfirmarPedidoRequest(
        @NotEmpty @Size(max = 100) List<@NotNull @Valid Item> carrito,
        @NotNull ModoEntrega modoEntrega,
        @Size(max = 255) String direccionEnvio,
        @PositiveOrZero int puntosUtilizados
) {
    public record Item(@NotNull @Positive Long varianteId, @Positive int cantidad) {}
}
