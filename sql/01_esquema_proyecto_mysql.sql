-- Esquema del proyecto previo, conservando tablas, atributos y restricciones.
-- No elimina bases ni tablas. Revise diferencias si existe un esquema anterior.
-- ============================================================================
-- SERVICIO NACIONAL DE APRENDIZAJE SENA
-- Evidencia: GA7 - Modulo de productos e inventario
-- Proyecto: ERP Cafe Aroma
-- Aprendiz: Javier Andres Guerrero Toro
-- Motor: MySQL 8.0
-- ============================================================================



CREATE DATABASE IF NOT EXISTS erp_cafe_aroma
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_spanish_ci;

USE erp_cafe_aroma;

-- --------------------------------------------------------------------------
-- Tabla: rol
-- --------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS rol (
  id_rol BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(40) NOT NULL,
  descripcion VARCHAR(150) NULL,
  estado BOOLEAN NOT NULL DEFAULT TRUE,
  CONSTRAINT pk_rol PRIMARY KEY (id_rol),
  CONSTRAINT uq_rol_nombre UNIQUE (nombre)
) ENGINE = InnoDB
  DEFAULT CHARACTER SET = utf8mb4
  COLLATE = utf8mb4_spanish_ci;

-- --------------------------------------------------------------------------
-- Tabla: usuario
-- --------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS usuario (
  id_usuario BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  id_rol BIGINT UNSIGNED NOT NULL,
  nombres VARCHAR(80) NOT NULL,
  apellidos VARCHAR(80) NOT NULL,
  numero_documento VARCHAR(25) NOT NULL,
  fecha_nacimiento DATE NOT NULL,
  correo VARCHAR(120) NOT NULL,
  clave_hash VARCHAR(255) NOT NULL,
  estado BOOLEAN NOT NULL DEFAULT TRUE,
  fecha_creacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT pk_usuario PRIMARY KEY (id_usuario),
  CONSTRAINT uq_usuario_documento UNIQUE (numero_documento),
  CONSTRAINT uq_usuario_correo UNIQUE (correo),
  CONSTRAINT fk_usuario_rol
    FOREIGN KEY (id_rol) REFERENCES rol (id_rol)
    ON UPDATE CASCADE
    ON DELETE RESTRICT,
  INDEX idx_usuario_rol (id_rol)
) ENGINE = InnoDB
  DEFAULT CHARACTER SET = utf8mb4
  COLLATE = utf8mb4_spanish_ci;

-- --------------------------------------------------------------------------
-- Tabla: categoria
-- --------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS categoria (
  id_categoria BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  nombre VARCHAR(80) NOT NULL,
  descripcion VARCHAR(180) NULL,
  estado BOOLEAN NOT NULL DEFAULT TRUE,
  CONSTRAINT pk_categoria PRIMARY KEY (id_categoria),
  CONSTRAINT uq_categoria_nombre UNIQUE (nombre)
) ENGINE = InnoDB
  DEFAULT CHARACTER SET = utf8mb4
  COLLATE = utf8mb4_spanish_ci;

-- --------------------------------------------------------------------------
-- Tabla: producto
-- --------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS producto (
  id_producto BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  id_categoria BIGINT UNSIGNED NOT NULL,
  codigo VARCHAR(30) NOT NULL,
  nombre VARCHAR(100) NOT NULL,
  descripcion VARCHAR(255) NULL,
  unidad_medida VARCHAR(20) NOT NULL,
  precio_venta DECIMAL(12,2) NOT NULL,
  stock_minimo DECIMAL(12,2) NOT NULL DEFAULT 0,
  estado BOOLEAN NOT NULL DEFAULT TRUE,
  CONSTRAINT pk_producto PRIMARY KEY (id_producto),
  CONSTRAINT uq_producto_codigo UNIQUE (codigo),
  CONSTRAINT ck_producto_precio CHECK (precio_venta >= 0),
  CONSTRAINT ck_producto_stock_minimo CHECK (stock_minimo >= 0),
  CONSTRAINT fk_producto_categoria
    FOREIGN KEY (id_categoria) REFERENCES categoria (id_categoria)
    ON UPDATE CASCADE
    ON DELETE RESTRICT,
  INDEX idx_producto_categoria (id_categoria),
  INDEX idx_producto_nombre (nombre)
) ENGINE = InnoDB
  DEFAULT CHARACTER SET = utf8mb4
  COLLATE = utf8mb4_spanish_ci;

-- --------------------------------------------------------------------------
-- Tabla: inventario
-- Relacion uno a uno con producto mediante la restriccion UNIQUE.
-- --------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS inventario (
  id_inventario BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  id_producto BIGINT UNSIGNED NOT NULL,
  stock_actual DECIMAL(12,2) NOT NULL DEFAULT 0,
  fecha_actualizacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
    ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT pk_inventario PRIMARY KEY (id_inventario),
  CONSTRAINT uq_inventario_producto UNIQUE (id_producto),
  CONSTRAINT ck_inventario_stock CHECK (stock_actual >= 0),
  CONSTRAINT fk_inventario_producto
    FOREIGN KEY (id_producto) REFERENCES producto (id_producto)
    ON UPDATE CASCADE
    ON DELETE RESTRICT,
  INDEX idx_inventario_stock (stock_actual)
) ENGINE = InnoDB
  DEFAULT CHARACTER SET = utf8mb4
  COLLATE = utf8mb4_spanish_ci;

-- --------------------------------------------------------------------------
-- Tabla: cliente
-- --------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS cliente (
  id_cliente BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  tipo_documento VARCHAR(20) NOT NULL,
  numero_documento VARCHAR(25) NOT NULL,
  nombre_completo VARCHAR(120) NOT NULL,
  telefono VARCHAR(25) NULL,
  correo VARCHAR(120) NULL,
  direccion VARCHAR(180) NULL,
  estado BOOLEAN NOT NULL DEFAULT TRUE,
  CONSTRAINT pk_cliente PRIMARY KEY (id_cliente),
  CONSTRAINT uq_cliente_documento UNIQUE (numero_documento),
  INDEX idx_cliente_nombre (nombre_completo)
) ENGINE = InnoDB
  DEFAULT CHARACTER SET = utf8mb4
  COLLATE = utf8mb4_spanish_ci;

-- --------------------------------------------------------------------------
-- Tabla: proveedor
-- --------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS proveedor (
  id_proveedor BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  tipo_documento VARCHAR(20) NOT NULL,
  numero_documento VARCHAR(25) NOT NULL,
  razon_social VARCHAR(140) NOT NULL,
  nombre_contacto VARCHAR(120) NULL,
  telefono VARCHAR(25) NULL,
  correo VARCHAR(120) NULL,
  direccion VARCHAR(180) NULL,
  estado BOOLEAN NOT NULL DEFAULT TRUE,
  CONSTRAINT pk_proveedor PRIMARY KEY (id_proveedor),
  CONSTRAINT uq_proveedor_documento UNIQUE (numero_documento),
  INDEX idx_proveedor_razon_social (razon_social)
) ENGINE = InnoDB
  DEFAULT CHARACTER SET = utf8mb4
  COLLATE = utf8mb4_spanish_ci;

-- --------------------------------------------------------------------------
-- Tabla: venta
-- --------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS venta (
  id_venta BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  id_cliente BIGINT UNSIGNED NULL,
  id_usuario BIGINT UNSIGNED NOT NULL,
  fecha DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  numero_factura VARCHAR(30) NOT NULL,
  medio_pago VARCHAR(30) NOT NULL,
  estado VARCHAR(20) NOT NULL DEFAULT 'REGISTRADA',
  CONSTRAINT pk_venta PRIMARY KEY (id_venta),
  CONSTRAINT uq_venta_numero_factura UNIQUE (numero_factura),
  CONSTRAINT ck_venta_estado
    CHECK (estado IN ('REGISTRADA', 'PAGADA', 'ANULADA')),
  CONSTRAINT fk_venta_cliente
    FOREIGN KEY (id_cliente) REFERENCES cliente (id_cliente)
    ON UPDATE CASCADE
    ON DELETE SET NULL,
  CONSTRAINT fk_venta_usuario
    FOREIGN KEY (id_usuario) REFERENCES usuario (id_usuario)
    ON UPDATE CASCADE
    ON DELETE RESTRICT,
  INDEX idx_venta_cliente (id_cliente),
  INDEX idx_venta_usuario (id_usuario),
  INDEX idx_venta_fecha (fecha)
) ENGINE = InnoDB
  DEFAULT CHARACTER SET = utf8mb4
  COLLATE = utf8mb4_spanish_ci;

-- --------------------------------------------------------------------------
-- Tabla: compra
-- --------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS compra (
  id_compra BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  id_proveedor BIGINT UNSIGNED NOT NULL,
  id_usuario BIGINT UNSIGNED NOT NULL,
  fecha DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  numero_factura_proveedor VARCHAR(40) NOT NULL,
  estado VARCHAR(20) NOT NULL DEFAULT 'REGISTRADA',
  CONSTRAINT pk_compra PRIMARY KEY (id_compra),
  CONSTRAINT uq_compra_proveedor_factura
    UNIQUE (id_proveedor, numero_factura_proveedor),
  CONSTRAINT ck_compra_estado
    CHECK (estado IN ('REGISTRADA', 'RECIBIDA', 'ANULADA')),
  CONSTRAINT fk_compra_proveedor
    FOREIGN KEY (id_proveedor) REFERENCES proveedor (id_proveedor)
    ON UPDATE CASCADE
    ON DELETE RESTRICT,
  CONSTRAINT fk_compra_usuario
    FOREIGN KEY (id_usuario) REFERENCES usuario (id_usuario)
    ON UPDATE CASCADE
    ON DELETE RESTRICT,
  INDEX idx_compra_proveedor (id_proveedor),
  INDEX idx_compra_usuario (id_usuario),
  INDEX idx_compra_fecha (fecha)
) ENGINE = InnoDB
  DEFAULT CHARACTER SET = utf8mb4
  COLLATE = utf8mb4_spanish_ci;

-- --------------------------------------------------------------------------
-- Tabla: detalle_venta
-- --------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS detalle_venta (
  id_detalle_venta BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  id_venta BIGINT UNSIGNED NOT NULL,
  id_producto BIGINT UNSIGNED NOT NULL,
  cantidad DECIMAL(12,2) NOT NULL,
  precio_unitario DECIMAL(12,2) NOT NULL,
  CONSTRAINT pk_detalle_venta PRIMARY KEY (id_detalle_venta),
  CONSTRAINT uq_detalle_venta_producto UNIQUE (id_venta, id_producto),
  CONSTRAINT ck_detalle_venta_cantidad CHECK (cantidad > 0),
  CONSTRAINT ck_detalle_venta_precio CHECK (precio_unitario >= 0),
  CONSTRAINT fk_detalle_venta_venta
    FOREIGN KEY (id_venta) REFERENCES venta (id_venta)
    ON UPDATE CASCADE
    ON DELETE CASCADE,
  CONSTRAINT fk_detalle_venta_producto
    FOREIGN KEY (id_producto) REFERENCES producto (id_producto)
    ON UPDATE CASCADE
    ON DELETE RESTRICT,
  INDEX idx_detalle_venta_venta (id_venta),
  INDEX idx_detalle_venta_producto (id_producto)
) ENGINE = InnoDB
  DEFAULT CHARACTER SET = utf8mb4
  COLLATE = utf8mb4_spanish_ci;

-- --------------------------------------------------------------------------
-- Tabla: detalle_compra
-- --------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS detalle_compra (
  id_detalle_compra BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  id_compra BIGINT UNSIGNED NOT NULL,
  id_producto BIGINT UNSIGNED NOT NULL,
  cantidad DECIMAL(12,2) NOT NULL,
  costo_unitario DECIMAL(12,2) NOT NULL,
  CONSTRAINT pk_detalle_compra PRIMARY KEY (id_detalle_compra),
  CONSTRAINT uq_detalle_compra_producto UNIQUE (id_compra, id_producto),
  CONSTRAINT ck_detalle_compra_cantidad CHECK (cantidad > 0),
  CONSTRAINT ck_detalle_compra_costo CHECK (costo_unitario >= 0),
  CONSTRAINT fk_detalle_compra_compra
    FOREIGN KEY (id_compra) REFERENCES compra (id_compra)
    ON UPDATE CASCADE
    ON DELETE CASCADE,
  CONSTRAINT fk_detalle_compra_producto
    FOREIGN KEY (id_producto) REFERENCES producto (id_producto)
    ON UPDATE CASCADE
    ON DELETE RESTRICT,
  INDEX idx_detalle_compra_compra (id_compra),
  INDEX idx_detalle_compra_producto (id_producto)
) ENGINE = InnoDB
  DEFAULT CHARACTER SET = utf8mb4
  COLLATE = utf8mb4_spanish_ci;

-- --------------------------------------------------------------------------
-- Vistas de apoyo para los reportes del ERP.
-- --------------------------------------------------------------------------
CREATE OR REPLACE VIEW vw_inventario_productos AS
SELECT
  p.id_producto,
  p.codigo,
  p.nombre AS producto,
  c.nombre AS categoria,
  p.unidad_medida,
  i.stock_actual,
  p.stock_minimo,
  CASE
    WHEN i.stock_actual <= p.stock_minimo THEN 'STOCK BAJO'
    ELSE 'DISPONIBLE'
  END AS nivel_inventario,
  i.fecha_actualizacion
FROM producto AS p
INNER JOIN categoria AS c
  ON c.id_categoria = p.id_categoria
INNER JOIN inventario AS i
  ON i.id_producto = p.id_producto;

CREATE OR REPLACE VIEW vw_resumen_ventas AS
SELECT
  v.id_venta,
  v.numero_factura,
  v.fecha,
  COALESCE(c.nombre_completo, 'VENTA DE MOSTRADOR') AS cliente,
  CONCAT(u.nombres, ' ', u.apellidos) AS usuario,
  v.medio_pago,
  v.estado,
  SUM(dv.cantidad * dv.precio_unitario) AS total_venta
FROM venta AS v
LEFT JOIN cliente AS c
  ON c.id_cliente = v.id_cliente
INNER JOIN usuario AS u
  ON u.id_usuario = v.id_usuario
INNER JOIN detalle_venta AS dv
  ON dv.id_venta = v.id_venta
GROUP BY
  v.id_venta,
  v.numero_factura,
  v.fecha,
  c.nombre_completo,
  u.nombres,
  u.apellidos,
  v.medio_pago,
  v.estado;





-- Verificacion del modelo fisico creado.
SHOW FULL TABLES FROM erp_cafe_aroma;

