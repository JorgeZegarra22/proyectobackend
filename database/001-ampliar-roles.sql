-- MySQL y MariaDB. Ejecutar una vez en bases creadas con ADMIN y CLIENTE.
ALTER TABLE usuario
    MODIFY COLUMN rol ENUM('ADMIN', 'CLIENTE', 'VENDEDOR', 'ALMACENERO') NOT NULL;
