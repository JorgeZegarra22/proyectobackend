-- Aplicar después de 001-ampliar-roles.sql en bases existentes.
UPDATE usuario
    SET rol = 'CLIENTE'
    WHERE rol = 'ALMACENERO';

ALTER TABLE usuario
    MODIFY COLUMN rol ENUM('ADMIN', 'CLIENTE', 'VENDEDOR') NOT NULL;
