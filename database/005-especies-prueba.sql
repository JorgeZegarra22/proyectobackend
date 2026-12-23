-- Catálogo Beta para una base local donde Spring ya creó las tablas y existe un ADMIN.
-- Ejecutar con la base de datos seleccionada, en UTF-8 y sin --force.
-- Las fichas, importes y existencias son de prueba. Imágenes ilustrativas en proyectofront/public/catalogo.
-- El comprobante BETA-ESPECIES-005 registra el inventario inicial; no representa una compra real.
-- Se puede volver a ejecutar sin volver a cargar stock, sobrescribir fichas ni reactivar registros.

SET NAMES utf8mb4;
SET @beta_lock_name = CONCAT(DATABASE(), ':catalogo-beta');
CREATE TEMPORARY TABLE beta_catalogo_lock (adquirido INT NOT NULL CHECK (adquirido = 1));
INSERT INTO beta_catalogo_lock VALUES (GET_LOCK(@beta_lock_name, 15));

CREATE TEMPORARY TABLE beta_catalogo (
    categoria VARCHAR(60) NOT NULL,
    especie VARCHAR(60) NOT NULL,
    producto VARCHAR(120) NOT NULL,
    descripcion VARCHAR(255) NOT NULL,
    peso VARCHAR(30),
    precio_original DECIMAL(8, 2) NOT NULL,
    precio_oferta DECIMAL(8, 2) NOT NULL,
    stock INT NOT NULL,
    imagen_url VARCHAR(255) NOT NULL
);

INSERT INTO beta_catalogo
    (categoria, especie, producto, descripcion, peso, precio_original, precio_oferta, stock, imagen_url)
VALUES
    ('Alimentos', 'Conejos', 'Heno de fleo para conejos', 'Heno de hierba timothy en hebras largas, en bolsa de 500 g.', '500 g', 26.9, 22.9, 18, '/catalogo/heno.webp'),
    ('Accesorios', 'Conejos', 'Túnel de mimbre para conejos', 'Túnel de fibras trenzadas para explorar y esconderse.', NULL, 44.9, 44.9, 10, '/catalogo/tunel.webp'),
    ('Alimentos', 'Aves', 'Mezcla de semillas para aves', 'Mezcla de semillas y mijo para aves pequeñas. Bolsa de 500 g.', '500 g', 19.9, 16.9, 25, '/catalogo/semillas.webp'),
    ('Juguetes', 'Aves', 'Columpio de madera para aves', 'Percha colgante con cuentas de colores y aro de sujeción.', NULL, 28.9, 24.9, 14, '/catalogo/columpio.webp'),
    ('Alimentos', 'Peces', 'Hojuelas para peces tropicales', 'Alimento en escamas de colores en frasco de 50 g.', '50 g', 17.9, 14.9, 30, '/catalogo/hojuelas.webp'),
    ('Accesorios', 'Peces', 'Cueva de roca para acuario', 'Adorno de resina con forma de arco de roca y plantas decorativas.', NULL, 39.9, 39.9, 12, '/catalogo/cueva.webp'),
    ('Juguetes', 'Hámsters', 'Rueda de ejercicio para hámster', 'Rueda de superficie continua en color turquesa con soporte de madera.', NULL, 64.9, 54.9, 9, '/catalogo/rueda.webp'),
    ('Accesorios', 'Hámsters', 'Casita de fresa para hámster', 'Refugio de cerámica con forma de fresa y entrada redonda.', NULL, 36.9, 32.9, 15, '/catalogo/casita.webp');

START TRANSACTION;

INSERT INTO categoria (nombre, imagen_url)
SELECT semilla.categoria, MIN(semilla.imagen_url)
FROM beta_catalogo semilla
WHERE NOT EXISTS (SELECT 1 FROM categoria c WHERE c.nombre = semilla.categoria)
GROUP BY semilla.categoria;

INSERT INTO especie (nombre, imagen_url)
SELECT semilla.especie, MIN(semilla.imagen_url)
FROM beta_catalogo semilla
WHERE NOT EXISTS (SELECT 1 FROM especie e WHERE e.nombre = semilla.especie)
GROUP BY semilla.especie;

INSERT INTO peso (valor)
SELECT DISTINCT semilla.peso
FROM beta_catalogo semilla
WHERE semilla.peso IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM peso p WHERE p.valor = semilla.peso);

INSERT INTO marca (nombre, imagen_url)
SELECT 'PetPatas Beta', MIN(semilla.imagen_url)
FROM beta_catalogo semilla
HAVING NOT EXISTS (SELECT 1 FROM marca m WHERE m.nombre = 'PetPatas Beta');

SET @beta_marca = (SELECT MIN(marca_id) FROM marca WHERE nombre = 'PetPatas Beta');

INSERT INTO producto (nombre, descripcion, categoria_id, especie_id, marca_id, is_deleted)
SELECT DISTINCT semilla.producto, semilla.descripcion, c.categoria_id, e.especie_id, @beta_marca, 0
FROM beta_catalogo semilla
JOIN categoria c ON c.categoria_id = (SELECT MIN(categoria_id) FROM categoria WHERE nombre = semilla.categoria)
JOIN especie e ON e.especie_id = (SELECT MIN(especie_id) FROM especie WHERE nombre = semilla.especie)
WHERE NOT EXISTS (
    SELECT 1 FROM producto p WHERE p.nombre = semilla.producto AND p.marca_id = @beta_marca
);

INSERT INTO variante (producto_id, peso_id, precio_original, precio_oferta, stock_minimo, is_deleted)
SELECT p.producto_id, w.peso_id, semilla.precio_original, semilla.precio_oferta, 3, 0
FROM beta_catalogo semilla
JOIN producto p ON p.marca_id = @beta_marca AND p.nombre = semilla.producto AND p.is_deleted = 0
LEFT JOIN peso w ON w.peso_id = (SELECT MIN(peso_id) FROM peso WHERE valor = semilla.peso)
WHERE NOT EXISTS (
    SELECT 1
    FROM variante v
    WHERE v.producto_id = p.producto_id AND v.peso_id <=> w.peso_id
      AND v.color_id IS NULL AND v.talla_id IS NULL
);

CREATE TEMPORARY TABLE beta_catalogo_variantes AS
SELECT v.variante_id, semilla.imagen_url, semilla.stock
FROM beta_catalogo semilla
JOIN producto p ON p.marca_id = @beta_marca AND p.nombre = semilla.producto AND p.is_deleted = 0
LEFT JOIN peso w ON w.peso_id = (SELECT MIN(peso_id) FROM peso WHERE valor = semilla.peso)
JOIN variante v ON v.producto_id = p.producto_id AND v.peso_id <=> w.peso_id
  AND v.color_id IS NULL AND v.talla_id IS NULL AND v.is_deleted = 0;

INSERT INTO imagen (variante_id, imagen_url)
SELECT semilla.variante_id, semilla.imagen_url
FROM beta_catalogo_variantes semilla
WHERE NOT EXISTS (SELECT 1 FROM imagen i WHERE i.variante_id = semilla.variante_id);

SET @beta_compra = (SELECT MIN(compra_id) FROM compra WHERE codigo_comprobante = 'BETA-ESPECIES-005');
SET @beta_admin = (SELECT MIN(usuario_id) FROM usuario WHERE rol = 'ADMIN' AND is_deleted = 0);

INSERT INTO compra (codigo_comprobante, url_imagen_comprobante, fecha_compra, fecha_registro, usuario_id, is_deleted)
SELECT 'BETA-ESPECIES-005', '', CURRENT_DATE, CURRENT_DATE, @beta_admin, 0
WHERE @beta_compra IS NULL;

SET @beta_compra = (SELECT MIN(compra_id) FROM compra WHERE codigo_comprobante = 'BETA-ESPECIES-005');

INSERT INTO lote (compra_id, variante_id, fecha_fabricacion, fecha_vencimiento, stock, is_deleted)
SELECT @beta_compra, semilla.variante_id, CURRENT_DATE, NULL, semilla.stock, 0
FROM beta_catalogo_variantes semilla
WHERE NOT EXISTS (
    SELECT 1 FROM lote l WHERE l.compra_id = @beta_compra AND l.variante_id = semilla.variante_id
);

-- Verifica que cada variante tenga un único lote de esta carga.
INSERT INTO beta_catalogo_lock
SELECT IF(COUNT(*) = 8 AND COUNT(DISTINCT v.variante_id) = 8, 1, 0)
FROM beta_catalogo_variantes v
JOIN lote l ON l.variante_id = v.variante_id AND l.compra_id = @beta_compra;

COMMIT;

DROP TEMPORARY TABLE beta_catalogo_variantes, beta_catalogo, beta_catalogo_lock;
DO RELEASE_LOCK(@beta_lock_name);
