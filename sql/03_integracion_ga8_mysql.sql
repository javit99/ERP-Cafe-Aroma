-- Ejecutar después de 01_esquema_proyecto_mysql.sql y 02_datos_modulo_mysql.sql.
SET NAMES utf8mb4;
USE erp_cafe_aroma;

INSERT IGNORE INTO rol (nombre, descripcion)
VALUES ('ADMINISTRADOR', 'Gestión integral'), ('EMPLEADO', 'Ventas y consulta de inventario');

CREATE TABLE IF NOT EXISTS movimiento_inventario (
    id_movimiento BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    id_producto BIGINT UNSIGNED NOT NULL,
    id_usuario BIGINT UNSIGNED NOT NULL,
    origen VARCHAR(10) NOT NULL,
    referencia VARCHAR(40) NOT NULL,
    cantidad_delta DECIMAL(12,2) NOT NULL,
    stock_resultante DECIMAL(12,2) NOT NULL,
    nota VARCHAR(180),
    fecha DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id_movimiento),
    CONSTRAINT fk_movimiento_producto FOREIGN KEY (id_producto) REFERENCES producto (id_producto),
    CONSTRAINT fk_movimiento_usuario FOREIGN KEY (id_usuario) REFERENCES usuario (id_usuario),
    CONSTRAINT ck_movimiento_origen CHECK (origen IN ('COMPRA', 'VENTA', 'AJUSTE')),
    CONSTRAINT ck_movimiento_cantidad CHECK (cantidad_delta <> 0),
    CONSTRAINT ck_movimiento_stock CHECK (stock_resultante >= 0),
    INDEX idx_movimiento_producto_fecha (id_producto, fecha)
) ENGINE = InnoDB DEFAULT CHARACTER SET = utf8mb4 COLLATE = utf8mb4_spanish_ci;
