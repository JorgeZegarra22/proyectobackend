-- Catálogo Beta para una base local donde Spring ya creó las tablas y existe un ADMIN.
-- Ejecutar con la base de datos seleccionada, en UTF-8 y sin --force.
-- Las fichas, importes y existencias son de prueba. Las fotografías públicas son ilustrativas.
-- El comprobante BETA-CATALOGO-001 registra el inventario inicial; no representa una compra real.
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
    ('Alimentos', 'Perros', 'Croquetas para perro adulto', 'Croquetas secas para la alimentación diaria de perros adultos. Disponible en bolsas de 1 y 3 kg.', '1 kg', 44.9, 39.9, 30, 'https://images.unsplash.com/photo-1676193866128-03a926df76ef?auto=format&fit=crop&w=720&q=80'),
    ('Alimentos', 'Gatos', 'Croquetas para gato adulto', 'Alimento seco de grano pequeño para gatos adultos. Presentación de 1 kg.', '1 kg', 49.9, 45.9, 25, 'https://images.unsplash.com/photo-1734655154254-69d1d67f6a4e?auto=format&fit=crop&w=720&q=80'),
    ('Alimentos', 'Perros', 'Alimento seco para cachorros', 'Croquetas de tamaño pequeño para cachorros. Presentación de 1 kg.', '1 kg', 53.9, 53.9, 20, 'https://us.k9felinenatural.com/cdn/shop/files/TransitionImgs1_1bbc664a-b592-4658-980e-2802c9c24900.webp?v=1773086081&width=600'),
    ('Alimentos', 'Gatos', 'Mix crujiente para gatos', 'Mezcla seca de bocados crujientes. Bolsa de 500 g.', '500 g', 28.9, 24.9, 22, 'https://dansmagamelle.fr/cdn/shop/articles/croquettes-sans-cereales-chien-chat_1200x1200_crop_center.png?v=1719911931&width=600'),
    ('Juguetes', 'Perros', 'Mordedor de cuerda trenzada', 'Cuerda de algodón trenzado para juegos supervisados de tirar y traer.', NULL, 19.9, 16.9, 32, 'https://headsupfortails.com/cdn/shop/files/DSC_6410copy.jpg?v=1759149864&width=640'),
    ('Juguetes', 'Perros', 'Pelota con cuerda', 'Pelota unida a una cuerda para lanzar y recuperar durante el juego.', NULL, 22.9, 22.9, 24, 'https://www.petscorner.co.uk/Images/Product/Default/large/great-small-ball-rope-tug-46cm-1.jpg'),
    ('Juguetes', 'Gatos', 'Varita de plumas', 'Varita con plumas y cascabel para juego interactivo.', NULL, 16.9, 14.9, 26, 'https://dam.elcorteingles.es/producto/www-001049512002343-00.jpg'),
    ('Juguetes', 'Gatos', 'Pelota sonora para gatos', 'Pelota ligera para hacerla rodar durante sesiones de juego.', NULL, 18.9, 18.9, 20, 'https://vitalpetproducts.co.uk/cdn/shop/files/73752-B_3000x3000_b28d927a-5bf8-4363-a164-564c53b5539e.png?v=1756460018&width=600'),
    ('Accesorios', 'Gatos', 'Comedero de cerámica', 'Cuenco de cerámica para agua o comida, fácil de limpiar.', NULL, 39.9, 34.9, 18, 'https://petsvilla.co.uk/cdn/shop/files/greatsmall-penrose-stoneware-pet-bowl-654817.jpg?v=1722833476&width=480'),
    ('Accesorios', 'Perros', 'Correa naranja de nailon', 'Correa de nailon con mosquetón para paseos diarios.', NULL, 34.9, 34.9, 20, 'https://www.terraindog.com/cdn/shop/products/49155-1.jpg?v=1685476211&width=600'),
    ('Accesorios', 'Gatos', 'Cama redonda de felpa', 'Cama acolchada con borde elevado para el descanso en interiores.', NULL, 69.9, 59.9, 14, 'https://m.media-amazon.com/images/I/416Yx9vac9L._SL500_.jpg'),
    ('Accesorios', 'Perros', 'Cepillo para pelaje', 'Cepillo con mango para el cuidado regular del pelaje.', NULL, 29.9, 29.9, 16, 'https://happet.net/cdn/shop/files/nunbell-slicker-brush-small.png?v=1746461105&width=600'),
    ('Alimentos', 'Perros', 'Croquetas para perro adulto', 'Croquetas secas para la alimentación diaria de perros adultos. Disponible en bolsas de 1 y 3 kg.', '3 kg', 109.9, 99.9, 16, 'https://images.unsplash.com/photo-1676193866128-03a926df76ef?auto=format&fit=crop&w=720&q=80');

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

SET @beta_compra = (SELECT MIN(compra_id) FROM compra WHERE codigo_comprobante = 'BETA-CATALOGO-001');
SET @beta_admin = (SELECT MIN(usuario_id) FROM usuario WHERE rol = 'ADMIN' AND is_deleted = 0);

INSERT INTO compra (codigo_comprobante, url_imagen_comprobante, fecha_compra, fecha_registro, usuario_id, is_deleted)
SELECT 'BETA-CATALOGO-001', '', CURRENT_DATE, CURRENT_DATE, @beta_admin, 0
WHERE @beta_compra IS NULL;

SET @beta_compra = (SELECT MIN(compra_id) FROM compra WHERE codigo_comprobante = 'BETA-CATALOGO-001');

INSERT INTO lote (compra_id, variante_id, fecha_fabricacion, fecha_vencimiento, stock, is_deleted)
SELECT @beta_compra, semilla.variante_id, CURRENT_DATE, NULL, semilla.stock, 0
FROM beta_catalogo_variantes semilla
WHERE NOT EXISTS (
    SELECT 1 FROM lote l WHERE l.compra_id = @beta_compra AND l.variante_id = semilla.variante_id
);

COMMIT;

DROP TEMPORARY TABLE beta_catalogo_variantes, beta_catalogo, beta_catalogo_lock;
DO RELEASE_LOCK(@beta_lock_name);
