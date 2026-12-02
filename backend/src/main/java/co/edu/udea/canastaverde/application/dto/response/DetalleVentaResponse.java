package co.edu.udea.canastaverde.application.dto.response;

import co.edu.udea.canastaverde.domain.entity.DetalleVenta;
import java.math.BigDecimal;

public record DetalleVentaResponse(Long productoId, String codigo, String producto, int cantidad,
                                   BigDecimal precioUnitario, BigDecimal subtotal) {

    public static DetalleVentaResponse from(DetalleVenta detalle) {
        return new DetalleVentaResponse(
                detalle.getProducto().getId(),
                detalle.getProducto().getCodigo(),
                detalle.getProducto().getNombre(),
                detalle.getCantidad(),
                detalle.getPrecioUnitario(),
                detalle.getSubtotal());
    }
}
