-- Conserva los valores históricos del enum mientras se normalizan los pedidos.
ALTER TABLE pedido
    MODIFY COLUMN estado_pedido ENUM('CANCELADO', 'COMPLETADO', 'EN_PROGRESO', 'PENDIENTE', 'PAGADO',
        'EN_PREPARACION', 'EN_CAMINO', 'ENTREGADO') NULL DEFAULT NULL,
    ADD COLUMN numero_seguimiento VARCHAR(80),
    ADD COLUMN repartidor_id BIGINT,
    ADD COLUMN latitud_entrega DOUBLE,
    ADD COLUMN longitud_entrega DOUBLE,
    ADD COLUMN ubicacion_actualizada DATETIME(6),
    ADD COLUMN ubicacion_simulada BIT NOT NULL DEFAULT 0;

UPDATE pedido
SET estado_pedido = CASE
    WHEN estado_pedido = 'CANCELADO' THEN 'CANCELADO'
    WHEN estado_pedido = 'COMPLETADO' OR progreso_entrega = 'ENTREGADO' THEN 'ENTREGADO'
    WHEN modo_entrega = 'ENVIO' AND progreso_entrega = 'EN_CAMINO' THEN 'EN_CAMINO'
    WHEN estado_pedido = 'EN_PROGRESO' THEN 'EN_PREPARACION'
    ELSE estado_pedido
END
WHERE estado_pedido IN ('COMPLETADO', 'EN_PROGRESO')
   OR (estado_pedido IS NOT NULL AND estado_pedido <> 'CANCELADO'
       AND (progreso_entrega = 'ENTREGADO' OR (modo_entrega = 'ENVIO' AND progreso_entrega = 'EN_CAMINO')));
