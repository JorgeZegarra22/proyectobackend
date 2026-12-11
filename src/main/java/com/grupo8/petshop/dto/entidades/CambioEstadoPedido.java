package com.grupo8.petshop.dto.entidades;

import com.grupo8.petshop.util.EstadoPedido;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CambioEstadoPedido(@NotNull EstadoPedido estadoPedido, @Size(max = 80) String numeroSeguimiento) {}
