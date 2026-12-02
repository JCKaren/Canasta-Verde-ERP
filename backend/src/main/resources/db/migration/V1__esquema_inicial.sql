CREATE TABLE categoria (
    id_categoria BIGSERIAL PRIMARY KEY,
    nombre VARCHAR(80) NOT NULL UNIQUE,
    descripcion VARCHAR(255)
);

CREATE TABLE proveedor (
    id_proveedor BIGSERIAL PRIMARY KEY,
    nit VARCHAR(20) NOT NULL UNIQUE,
    razon_social VARCHAR(150) NOT NULL,
    contacto VARCHAR(100),
    telefono VARCHAR(20),
    email VARCHAR(120),
    tiempo_entrega_dias INTEGER NOT NULL CHECK (tiempo_entrega_dias > 0),
    activo BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE sucursal (
    id_sucursal BIGSERIAL PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL UNIQUE,
    direccion VARCHAR(200) NOT NULL,
    ciudad VARCHAR(80) NOT NULL,
    activa BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE producto (
    id_producto BIGSERIAL PRIMARY KEY,
    codigo VARCHAR(30) NOT NULL UNIQUE,
    nombre VARCHAR(150) NOT NULL,
    id_categoria BIGINT NOT NULL REFERENCES categoria (id_categoria),
    id_proveedor BIGINT NOT NULL REFERENCES proveedor (id_proveedor),
    costo_unitario NUMERIC(14, 2) NOT NULL CHECK (costo_unitario > 0),
    precio_venta NUMERIC(14, 2) NOT NULL,
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT ck_producto_precio_costo CHECK (precio_venta >= costo_unitario)
);

CREATE TABLE inventario (
    id_inventario BIGSERIAL PRIMARY KEY,
    id_producto BIGINT NOT NULL REFERENCES producto (id_producto),
    id_sucursal BIGINT NOT NULL REFERENCES sucursal (id_sucursal),
    stock_actual INTEGER NOT NULL DEFAULT 0 CHECK (stock_actual >= 0),
    stock_minimo INTEGER NOT NULL DEFAULT 0 CHECK (stock_minimo >= 0),
    fecha_actualizacion TIMESTAMP NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_inventario_producto_sucursal UNIQUE (id_producto, id_sucursal)
);

CREATE TABLE cliente (
    id_cliente BIGSERIAL PRIMARY KEY,
    documento VARCHAR(20) NOT NULL UNIQUE,
    nombre VARCHAR(150) NOT NULL,
    telefono VARCHAR(20),
    email VARCHAR(120),
    fecha_registro DATE NOT NULL DEFAULT CURRENT_DATE
);

CREATE TABLE usuario (
    id_usuario BIGSERIAL PRIMARY KEY,
    nombre VARCHAR(120) NOT NULL,
    email VARCHAR(120) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    rol VARCHAR(20) NOT NULL CHECK (rol IN ('GERENTE', 'ADMIN_SUCURSAL', 'CAJERO', 'COMPRADOR')),
    id_sucursal BIGINT REFERENCES sucursal (id_sucursal),
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT ck_usuario_sucursal CHECK (rol NOT IN ('ADMIN_SUCURSAL', 'CAJERO') OR id_sucursal IS NOT NULL)
);

CREATE TABLE venta (
    id_venta BIGSERIAL PRIMARY KEY,
    fecha TIMESTAMP NOT NULL DEFAULT NOW(),
    total NUMERIC(14, 2) NOT NULL CHECK (total >= 0),
    estado VARCHAR(20) NOT NULL CHECK (estado IN ('CONFIRMADA', 'ANULADA')),
    id_cliente BIGINT REFERENCES cliente (id_cliente),
    id_sucursal BIGINT NOT NULL REFERENCES sucursal (id_sucursal),
    id_usuario BIGINT NOT NULL REFERENCES usuario (id_usuario)
);

CREATE TABLE detalle_venta (
    id_detalle BIGSERIAL PRIMARY KEY,
    id_venta BIGINT NOT NULL REFERENCES venta (id_venta) ON DELETE CASCADE,
    id_producto BIGINT NOT NULL REFERENCES producto (id_producto),
    cantidad INTEGER NOT NULL CHECK (cantidad > 0),
    precio_unitario NUMERIC(14, 2) NOT NULL CHECK (precio_unitario >= 0),
    costo_unitario NUMERIC(14, 2) NOT NULL CHECK (costo_unitario >= 0),
    subtotal NUMERIC(14, 2) NOT NULL CHECK (subtotal >= 0)
);

CREATE TABLE orden_compra (
    id_orden BIGSERIAL PRIMARY KEY,
    id_proveedor BIGINT NOT NULL REFERENCES proveedor (id_proveedor),
    id_sucursal BIGINT NOT NULL REFERENCES sucursal (id_sucursal),
    fecha_creacion TIMESTAMP NOT NULL DEFAULT NOW(),
    fecha_esperada DATE NOT NULL,
    fecha_recepcion DATE,
    estado VARCHAR(20) NOT NULL CHECK (estado IN ('PENDIENTE', 'APROBADA', 'RECIBIDA', 'CANCELADA')),
    origen VARCHAR(20) NOT NULL CHECK (origen IN ('MANUAL', 'ALERTA', 'AGENTE')),
    total NUMERIC(14, 2) NOT NULL CHECK (total >= 0),
    id_usuario_creador BIGINT NOT NULL REFERENCES usuario (id_usuario),
    id_usuario_aprobador BIGINT REFERENCES usuario (id_usuario),
    CONSTRAINT ck_orden_recepcion CHECK (estado <> 'RECIBIDA' OR fecha_recepcion IS NOT NULL)
);

CREATE TABLE detalle_orden (
    id_detalle_orden BIGSERIAL PRIMARY KEY,
    id_orden BIGINT NOT NULL REFERENCES orden_compra (id_orden) ON DELETE CASCADE,
    id_producto BIGINT NOT NULL REFERENCES producto (id_producto),
    cantidad INTEGER NOT NULL CHECK (cantidad > 0),
    costo_unitario NUMERIC(14, 2) NOT NULL CHECK (costo_unitario >= 0),
    subtotal NUMERIC(14, 2) NOT NULL CHECK (subtotal >= 0)
);

CREATE TABLE alerta_stock (
    id_alerta BIGSERIAL PRIMARY KEY,
    id_inventario BIGINT NOT NULL REFERENCES inventario (id_inventario),
    fecha TIMESTAMP NOT NULL DEFAULT NOW(),
    stock_registrado INTEGER NOT NULL CHECK (stock_registrado >= 0),
    estado VARCHAR(20) NOT NULL CHECK (estado IN ('ABIERTA', 'ATENDIDA')),
    id_orden BIGINT REFERENCES orden_compra (id_orden)
);

CREATE TABLE bitacora (
    id_bitacora BIGSERIAL PRIMARY KEY,
    fecha TIMESTAMP NOT NULL DEFAULT NOW(),
    tipo VARCHAR(20) NOT NULL CHECK (tipo IN ('OPERACION', 'SEGURIDAD', 'AGENTE')),
    usuario VARCHAR(120) NOT NULL,
    accion VARCHAR(60) NOT NULL,
    entidad VARCHAR(60) NOT NULL,
    detalle VARCHAR(1000),
    resultado VARCHAR(20) NOT NULL CHECK (resultado IN ('EXITO', 'FALLO'))
);

CREATE INDEX ix_producto_categoria ON producto (id_categoria);
CREATE INDEX ix_producto_proveedor ON producto (id_proveedor);
CREATE INDEX ix_inventario_sucursal ON inventario (id_sucursal);
CREATE INDEX ix_venta_fecha ON venta (fecha);
CREATE INDEX ix_venta_sucursal_fecha ON venta (id_sucursal, fecha);
CREATE INDEX ix_venta_cliente ON venta (id_cliente);
CREATE INDEX ix_detalle_venta_venta ON detalle_venta (id_venta);
CREATE INDEX ix_detalle_venta_producto ON detalle_venta (id_producto);
CREATE INDEX ix_orden_estado ON orden_compra (estado);
CREATE INDEX ix_orden_fecha_esperada ON orden_compra (fecha_esperada);
CREATE INDEX ix_detalle_orden_orden ON detalle_orden (id_orden);
CREATE INDEX ix_alerta_estado ON alerta_stock (estado);
CREATE INDEX ix_alerta_inventario ON alerta_stock (id_inventario);
CREATE INDEX ix_bitacora_fecha ON bitacora (fecha);
