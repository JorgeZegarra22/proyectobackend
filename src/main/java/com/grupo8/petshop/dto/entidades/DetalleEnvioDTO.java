package com.grupo8.petshop.dto.entidades;

import com.fasterxml.jackson.annotation.JsonIgnore;

public record DetalleEnvioDTO(
        @JsonIgnore Long pedidoId, Long detalleId, Long varianteId, String producto,
        String talla, String color, String peso, int cantidad
) {}
