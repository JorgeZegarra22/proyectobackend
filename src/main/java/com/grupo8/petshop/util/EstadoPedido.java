package com.grupo8.petshop.util;

public enum EstadoPedido {
    PENDIENTE, EN_PROGRESO, CANCELADO, COMPLETADO, PAGADO, EN_PREPARACION, EN_CAMINO, ENTREGADO;

    public static EstadoPedido actual(EstadoPedido estado, ProgresoEntrega progreso) {
        if (estado == CANCELADO) return CANCELADO;
        if (estado == ENTREGADO || estado == COMPLETADO || progreso == ProgresoEntrega.ENTREGADO) return ENTREGADO;
        if (estado == EN_CAMINO || progreso == ProgresoEntrega.EN_CAMINO) return EN_CAMINO;
        if (estado == EN_PROGRESO || estado == EN_PREPARACION) return EN_PREPARACION;
        return estado == null ? PENDIENTE : estado;
    }
}