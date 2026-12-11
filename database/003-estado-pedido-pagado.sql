-- Amplía el enum sin modificar los estados de los pedidos existentes.
ALTER TABLE pedido
    MODIFY COLUMN estado_pedido ENUM('CANCELADO', 'COMPLETADO', 'EN_PROGRESO', 'PENDIENTE', 'PAGADO')
    NULL DEFAULT NULL;
