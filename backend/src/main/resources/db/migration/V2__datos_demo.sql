CREATE EXTENSION IF NOT EXISTS pgcrypto;

ALTER SEQUENCE categoria_id_categoria_seq RESTART WITH 1;
ALTER SEQUENCE proveedor_id_proveedor_seq RESTART WITH 1;
ALTER SEQUENCE sucursal_id_sucursal_seq RESTART WITH 1;
ALTER SEQUENCE producto_id_producto_seq RESTART WITH 1;
ALTER SEQUENCE usuario_id_usuario_seq RESTART WITH 1;
ALTER SEQUENCE cliente_id_cliente_seq RESTART WITH 1;

INSERT INTO categoria (nombre, descripcion) VALUES
('Lácteos', 'Leche, quesos, yogures y derivados'),
('Granos y abarrotes', 'Arroz, fríjol, lenteja, aceite, azúcar y pasta'),
('Frutas y verduras', 'Productos frescos de origen agrícola'),
('Carnes', 'Res, cerdo y pollo'),
('Aseo', 'Productos de limpieza para el hogar'),
('Bebidas', 'Gaseosas, jugos y agua');

INSERT INTO proveedor (nit, razon_social, contacto, telefono, email, tiempo_entrega_dias) VALUES
('900100200-1', 'Lácteos del Valle de Aburrá S.A.S.', 'Laura Gómez', '6044440101', 'pedidos@lacteosaburra.test', 2),
('900100300-2', 'Distribuidora Granos Andinos S.A.S.', 'Andrés Ruiz', '6044440202', 'ventas@granosandinos.test', 4),
('900100400-3', 'Agrofrescos de Oriente S.A.S.', 'Paula Henao', '6044440303', 'comercial@agrofrescos.test', 1),
('900100500-4', 'Cárnicos La Montaña S.A.S.', 'Jorge Ospina', '6044440404', 'despachos@carnicosmontana.test', 2),
('900100600-5', 'Química Hogar Limpio S.A.S.', 'Diana Restrepo', '6044440505', 'pedidos@hogarlimpio.test', 5),
('900100700-6', 'Bebidas Refrescantes del Norte S.A.S.', 'Camilo Vélez', '6044440606', 'ventas@bebidasnorte.test', 3);

INSERT INTO sucursal (nombre, direccion, ciudad) VALUES
('Canasta Verde Laureles', 'Circular 1 # 70-15', 'Medellín'),
('Canasta Verde Envigado', 'Carrera 43A # 38 Sur-20', 'Envigado'),
('Canasta Verde Itagüí', 'Calle 50 # 48-30', 'Itagüí'),
('Canasta Verde Bello', 'Diagonal 55 # 40-12', 'Bello');

INSERT INTO producto (codigo, nombre, id_categoria, id_proveedor, costo_unitario, precio_venta) VALUES
('LAC-001', 'Leche entera 1 L', 1, 1, 3200, 4300),
('LAC-002', 'Queso campesino 500 g', 1, 1, 9800, 13500),
('LAC-003', 'Yogur de fresa 1 L', 1, 1, 5600, 7900),
('LAC-004', 'Mantequilla 250 g', 1, 1, 6200, 8600),
('LAC-005', 'Kumis 1 L', 1, 1, 4800, 6500),
('GRA-001', 'Arroz blanco 1 kg', 2, 2, 3400, 4500),
('GRA-002', 'Fríjol cargamanto 500 g', 2, 2, 5200, 7200),
('GRA-003', 'Lenteja 500 g', 2, 2, 2900, 4100),
('GRA-004', 'Aceite vegetal 1 L', 2, 2, 8100, 10900),
('GRA-005', 'Azúcar 1 kg', 2, 2, 3600, 4800),
('GRA-006', 'Pasta spaghetti 500 g', 2, 2, 2300, 3300),
('GRA-007', 'Quinua orgánica 500 g', 2, 2, 11000, 14900),
('FRU-001', 'Banano kg', 3, 3, 1900, 2900),
('FRU-002', 'Tomate chonto kg', 3, 3, 2600, 3900),
('FRU-003', 'Papa pastusa kg', 3, 3, 1700, 2600),
('FRU-004', 'Aguacate Hass und', 3, 3, 2400, 3800),
('FRU-005', 'Pitahaya kg', 3, 3, 9500, 13800),
('CAR-001', 'Pechuga de pollo kg', 4, 4, 13500, 18200),
('CAR-002', 'Carne molida de res kg', 4, 4, 17800, 23900),
('CAR-003', 'Lomo de cerdo kg', 4, 4, 16200, 21800),
('CAR-004', 'Costilla de cordero kg', 4, 4, 32000, 41500),
('ASE-001', 'Detergente en polvo 1 kg', 5, 5, 7400, 9900),
('ASE-002', 'Lavaloza líquido 500 ml', 5, 5, 4300, 5900),
('ASE-003', 'Papel higiénico x12', 5, 5, 14200, 18900),
('ASE-004', 'Blanqueador 2 L', 5, 5, 4100, 5600),
('ASE-005', 'Limpiador de vidrios premium', 5, 5, 9800, 13200),
('BEB-001', 'Gaseosa cola 1.5 L', 6, 6, 3900, 5600),
('BEB-002', 'Agua sin gas 600 ml', 6, 6, 1100, 1900),
('BEB-003', 'Jugo de naranja 1 L', 6, 6, 4200, 6100),
('BEB-004', 'Té verde importado 500 ml', 6, 6, 6900, 9400);

INSERT INTO usuario (nombre, email, password_hash, rol, id_sucursal) VALUES
('Gerencia General', 'gerente@canastaverde.test', crypt('CanastaVerde2026*', gen_salt('bf', 10)), 'GERENTE', NULL),
('Compras Central', 'compras@canastaverde.test', crypt('CanastaVerde2026*', gen_salt('bf', 10)), 'COMPRADOR', NULL),
('Admin Laureles', 'admin.laureles@canastaverde.test', crypt('CanastaVerde2026*', gen_salt('bf', 10)), 'ADMIN_SUCURSAL', 1),
('Admin Envigado', 'admin.envigado@canastaverde.test', crypt('CanastaVerde2026*', gen_salt('bf', 10)), 'ADMIN_SUCURSAL', 2),
('Admin Itagüí', 'admin.itagui@canastaverde.test', crypt('CanastaVerde2026*', gen_salt('bf', 10)), 'ADMIN_SUCURSAL', 3),
('Admin Bello', 'admin.bello@canastaverde.test', crypt('CanastaVerde2026*', gen_salt('bf', 10)), 'ADMIN_SUCURSAL', 4),
('Cajero Laureles', 'cajero.laureles@canastaverde.test', crypt('CanastaVerde2026*', gen_salt('bf', 10)), 'CAJERO', 1),
('Cajero Envigado', 'cajero.envigado@canastaverde.test', crypt('CanastaVerde2026*', gen_salt('bf', 10)), 'CAJERO', 2),
('Cajero Itagüí', 'cajero.itagui@canastaverde.test', crypt('CanastaVerde2026*', gen_salt('bf', 10)), 'CAJERO', 3),
('Cajero Bello', 'cajero.bello@canastaverde.test', crypt('CanastaVerde2026*', gen_salt('bf', 10)), 'CAJERO', 4);

INSERT INTO cliente (documento, nombre, telefono, email, fecha_registro)
SELECT
    (1000000000 + n * 7919)::TEXT,
    (ARRAY['Ana', 'Luis', 'Carolina', 'Santiago', 'Valentina', 'Mateo', 'Daniela', 'Sebastián', 'Isabella', 'Juan'])[1 + (n % 10)]
        || ' ' ||
    (ARRAY['Restrepo', 'Gómez', 'Zapata', 'Osorio', 'Mejía', 'Arango', 'Cardona', 'Correa'])[1 + (n % 8)]
        || ' ' || LPAD(n::TEXT, 3, '0'),
    '300' || LPAD((n * 37)::TEXT, 7, '0'),
    'cliente' || n || '@correo.test',
    CURRENT_DATE - (200 + n)
FROM generate_series(1, 60) AS n;

DO $$
DECLARE
    v_dia INTEGER;
    v_sucursal RECORD;
    v_ventas_dia INTEGER;
    v_venta BIGINT;
    v_cliente BIGINT;
    v_cajero BIGINT;
    v_items INTEGER;
    v_producto RECORD;
    v_cantidad INTEGER;
    v_fecha TIMESTAMP;
    v_factor_sucursal NUMERIC;
BEGIN
    PERFORM setseed(0.42);
    CREATE TEMP TABLE peso_producto (id_producto BIGINT PRIMARY KEY, peso NUMERIC, lento BOOLEAN) ON COMMIT DROP;
    INSERT INTO peso_producto
    SELECT id_producto,
           CASE WHEN codigo IN ('GRA-007', 'FRU-005', 'CAR-004', 'ASE-005', 'BEB-004') THEN 0.15
                WHEN codigo IN ('LAC-001', 'GRA-001', 'FRU-001', 'BEB-001', 'CAR-001') THEN 4
                ELSE 1 END,
           codigo IN ('GRA-007', 'FRU-005', 'CAR-004', 'ASE-005', 'BEB-004')
    FROM producto;

    FOR v_dia IN REVERSE 180..0 LOOP
        FOR v_sucursal IN SELECT id_sucursal FROM sucursal ORDER BY id_sucursal LOOP
            v_factor_sucursal := CASE v_sucursal.id_sucursal WHEN 1 THEN 1.3 WHEN 2 THEN 1.1 WHEN 3 THEN 0.9 ELSE 0.6 END;
            v_ventas_dia := GREATEST(1, ROUND((3 + random() * 4) * v_factor_sucursal * (1 + (180 - v_dia) / 360.0)));
            SELECT id_usuario INTO v_cajero FROM usuario WHERE rol = 'CAJERO' AND id_sucursal = v_sucursal.id_sucursal;

            FOR i IN 1..v_ventas_dia LOOP
                v_fecha := date_trunc('day', NOW()) - (v_dia || ' days')::INTERVAL
                           + ((8 + floor(random() * 12)) || ' hours')::INTERVAL
                           + (floor(random() * 60) || ' minutes')::INTERVAL;
                IF v_fecha > NOW() THEN
                    v_fecha := NOW() - (floor(random() * 120) || ' minutes')::INTERVAL;
                END IF;

                v_cliente := NULL;
                IF random() < 0.65 THEN
                    v_cliente := 1 + floor(power(random(), 2) * 60)::BIGINT;
                END IF;

                INSERT INTO venta (fecha, total, estado, id_cliente, id_sucursal, id_usuario)
                VALUES (v_fecha, 0, CASE WHEN random() < 0.02 THEN 'ANULADA' ELSE 'CONFIRMADA' END,
                        v_cliente, v_sucursal.id_sucursal, v_cajero)
                RETURNING id_venta INTO v_venta;

                v_items := 1 + floor(random() * 4)::INTEGER;
                FOR v_producto IN
                    SELECT p.id_producto, p.precio_venta, p.costo_unitario
                    FROM producto p
                    JOIN peso_producto w ON w.id_producto = p.id_producto
                    WHERE NOT (w.lento AND v_dia < 45)
                    ORDER BY -ln(1 - random()) / w.peso
                    LIMIT v_items
                LOOP
                    v_cantidad := 1 + floor(random() * 3)::INTEGER;
                    INSERT INTO detalle_venta (id_venta, id_producto, cantidad, precio_unitario, costo_unitario, subtotal)
                    VALUES (v_venta, v_producto.id_producto, v_cantidad, v_producto.precio_venta,
                            v_producto.costo_unitario, v_cantidad * v_producto.precio_venta);
                END LOOP;

                UPDATE venta
                SET total = (SELECT COALESCE(SUM(subtotal), 0) FROM detalle_venta WHERE id_venta = v_venta)
                WHERE id_venta = v_venta;
            END LOOP;
        END LOOP;
    END LOOP;
END $$;

INSERT INTO inventario (id_producto, id_sucursal, stock_actual, stock_minimo, fecha_actualizacion)
SELECT p.id_producto,
       s.id_sucursal,
       CASE
           WHEN (p.id_producto + s.id_sucursal) % 17 = 0 THEN 0
           WHEN (p.id_producto * s.id_sucursal) % 7 = 0 THEN 3 + (p.id_producto % 5)
           WHEN p.codigo IN ('GRA-007', 'FRU-005', 'CAR-004', 'ASE-005', 'BEB-004') THEN 45 + (p.id_producto % 20)
           ELSE 25 + ((p.id_producto * 13 + s.id_sucursal * 7) % 60)
       END,
       CASE WHEN p.codigo IN ('LAC-001', 'GRA-001', 'FRU-001', 'BEB-001', 'CAR-001') THEN 30 ELSE 12 END,
       NOW()
FROM producto p
CROSS JOIN sucursal s;

INSERT INTO alerta_stock (id_inventario, fecha, stock_registrado, estado)
SELECT id_inventario, NOW() - INTERVAL '1 day', stock_actual, 'ABIERTA'
FROM inventario
WHERE stock_actual < stock_minimo;

DO $$
DECLARE
    v_n INTEGER;
    v_orden BIGINT;
    v_proveedor RECORD;
    v_sucursal BIGINT;
    v_creacion TIMESTAMP;
    v_esperada DATE;
    v_estado VARCHAR(20);
    v_recepcion DATE;
    v_aprobador BIGINT;
    v_admin BIGINT;
    v_comprador BIGINT;
    v_aleatorio DOUBLE PRECISION;
BEGIN
    PERFORM setseed(0.21);
    SELECT id_usuario INTO v_comprador FROM usuario WHERE rol = 'COMPRADOR' LIMIT 1;

    FOR v_n IN 1..48 LOOP
        SELECT id_proveedor, tiempo_entrega_dias INTO v_proveedor
        FROM proveedor ORDER BY random() LIMIT 1;
        v_sucursal := 1 + floor(random() * 4)::BIGINT;
        SELECT id_usuario INTO v_admin FROM usuario WHERE rol = 'ADMIN_SUCURSAL' AND id_sucursal = v_sucursal;

        v_creacion := date_trunc('day', NOW()) - ((175 - v_n * 3.6)::INTEGER || ' days')::INTERVAL + INTERVAL '9 hours';
        v_esperada := (v_creacion + (v_proveedor.tiempo_entrega_dias || ' days')::INTERVAL)::DATE;
        v_aleatorio := random();
        v_recepcion := NULL;
        v_aprobador := v_comprador;

        IF v_esperada > CURRENT_DATE THEN
            v_estado := CASE WHEN v_aleatorio < 0.5 THEN 'PENDIENTE' ELSE 'APROBADA' END;
            IF v_estado = 'PENDIENTE' THEN
                v_aprobador := NULL;
            END IF;
        ELSIF v_aleatorio < 0.06 THEN
            v_estado := 'CANCELADA';
            v_aprobador := NULL;
        ELSIF v_aleatorio < 0.12 THEN
            v_estado := 'APROBADA';
        ELSE
            v_estado := 'RECIBIDA';
            v_recepcion := LEAST(CURRENT_DATE,
                v_esperada + CASE WHEN random() < 0.82 THEN -floor(random() * 2)::INTEGER ELSE 1 + floor(random() * 4)::INTEGER END);
        END IF;

        INSERT INTO orden_compra (id_proveedor, id_sucursal, fecha_creacion, fecha_esperada, fecha_recepcion, estado,
                                  origen, total, id_usuario_creador, id_usuario_aprobador)
        VALUES (v_proveedor.id_proveedor, v_sucursal, v_creacion, v_esperada, v_recepcion, v_estado,
                CASE WHEN random() < 0.4 THEN 'ALERTA' ELSE 'MANUAL' END, 0, v_admin, v_aprobador)
        RETURNING id_orden INTO v_orden;

        INSERT INTO detalle_orden (id_orden, id_producto, cantidad, costo_unitario, subtotal)
        SELECT v_orden, p.id_producto, c.cantidad, p.costo_unitario, c.cantidad * p.costo_unitario
        FROM (
            SELECT id_producto, costo_unitario
            FROM producto
            WHERE id_proveedor = v_proveedor.id_proveedor
            ORDER BY random()
            LIMIT 3
        ) p
        CROSS JOIN LATERAL (SELECT (20 + floor(random() * 40))::INTEGER + p.id_producto * 0 AS cantidad) c;

        UPDATE orden_compra
        SET total = (SELECT COALESCE(SUM(subtotal), 0) FROM detalle_orden WHERE id_orden = v_orden)
        WHERE id_orden = v_orden;
    END LOOP;
END $$;
