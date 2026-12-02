CREATE VIEW v_venta_confirmada AS
SELECT d.id_detalle,
       v.id_venta,
       v.fecha,
       v.id_cliente,
       s.id_sucursal,
       s.nombre AS sucursal,
       c.id_categoria,
       c.nombre AS categoria,
       p.id_producto,
       p.codigo,
       p.nombre AS producto,
       d.cantidad,
       d.subtotal,
       d.costo_unitario * d.cantidad AS costo
FROM detalle_venta d
JOIN venta v ON v.id_venta = d.id_venta
JOIN sucursal s ON s.id_sucursal = v.id_sucursal
JOIN producto p ON p.id_producto = d.id_producto
JOIN categoria c ON c.id_categoria = p.id_categoria
WHERE v.estado = 'CONFIRMADA';
