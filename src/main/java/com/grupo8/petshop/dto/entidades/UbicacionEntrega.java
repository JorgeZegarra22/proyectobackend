package com.grupo8.petshop.dto.entidades;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public record UbicacionEntrega(Double latitud, Double longitud, Instant actualizada,
                               boolean simulada, boolean finalizada) {
    public record Cambio(
            @NotNull @DecimalMin("-90") @DecimalMax("90") Double latitud,
            @NotNull @DecimalMin("-180") @DecimalMax("180") Double longitud,
            boolean simulada) {}
}
