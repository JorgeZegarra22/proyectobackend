package com.grupo8.petshop.dto.entidades;

import java.time.LocalDate;

public record LoteInventarioDTO(
        Long loteId, Long varianteId, String producto, int stock, LocalDate fechaVencimiento
) {}
