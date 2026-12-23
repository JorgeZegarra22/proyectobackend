-- MariaDB portable. Las filas históricas conservan su método y estado.
ALTER TABLE pedido
    MODIFY metodo_pago ENUM('CREDITO','DEBITO','STRIPE') NULL,
    ADD COLUMN IF NOT EXISTS stripe_session_id VARCHAR(255) CHARACTER SET ascii COLLATE ascii_bin NULL,
    ADD COLUMN IF NOT EXISTS estado_pago VARCHAR(24) NULL,
    ADD COLUMN IF NOT EXISTS checkout_url TEXT NULL,
    ADD COLUMN IF NOT EXISTS importe_centimos BIGINT NULL,
    ADD COLUMN IF NOT EXISTS solicitud_hash VARCHAR(64) NULL,
    ADD UNIQUE INDEX IF NOT EXISTS uk_pedido_stripe (stripe_session_id);
CREATE TABLE IF NOT EXISTS reserva_checkout (
    pedido_id BIGINT NOT NULL,
    lote_id BIGINT NOT NULL,
    unidades INT NOT NULL,
    PRIMARY KEY (pedido_id, lote_id),
    FOREIGN KEY (pedido_id) REFERENCES pedido(pedido_id),
    FOREIGN KEY (lote_id) REFERENCES lote(lote_id)
) ENGINE=InnoDB;
