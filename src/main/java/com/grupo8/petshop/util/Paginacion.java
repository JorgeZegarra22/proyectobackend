package com.grupo8.petshop.util;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

public final class Paginacion {
    public static final int TAMANO_PREDETERMINADO = 10;
    private static final int TAMANO_MAXIMO = 20;

    private Paginacion() {}

    public static PageRequest limitar(Pageable pageable) {
        return PageRequest.of(pageable.getPageNumber(), Math.min(pageable.getPageSize(), TAMANO_MAXIMO));
    }
}
