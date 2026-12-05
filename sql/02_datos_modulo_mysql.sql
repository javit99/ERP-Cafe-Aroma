SET NAMES utf8mb4;
USE erp_cafe_aroma;
INSERT IGNORE INTO categoria(nombre,descripcion) VALUES ('Bebidas','Café y bebidas de la casa'),('Panadería','Productos de panadería');
INSERT IGNORE INTO producto(id_categoria,codigo,nombre,descripcion,unidad_medida,precio_venta,stock_minimo)
SELECT id_categoria,'P-001','Café de origen','Café tostado de la casa','paquete',28000,5 FROM categoria WHERE nombre='Bebidas';
INSERT IGNORE INTO producto(id_categoria,codigo,nombre,descripcion,unidad_medida,precio_venta,stock_minimo)
SELECT id_categoria,'P-002','Croissant artesanal','Panadería de la casa','unidad',6500,3 FROM categoria WHERE nombre='Panadería';
INSERT INTO inventario(id_producto,stock_actual)
SELECT p.id_producto,0 FROM producto p WHERE NOT EXISTS(SELECT 1 FROM inventario i WHERE i.id_producto=p.id_producto);
SELECT p.codigo,p.nombre,c.nombre AS categoria,p.precio_venta,i.stock_actual
FROM producto p JOIN categoria c ON c.id_categoria=p.id_categoria JOIN inventario i ON i.id_producto=p.id_producto;
