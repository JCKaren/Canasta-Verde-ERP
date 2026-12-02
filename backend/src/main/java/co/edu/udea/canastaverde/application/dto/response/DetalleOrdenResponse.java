package co.edu.udea.canastaverde.application.dto.response;

import co.edu.udea.canastaverde.domain.entity.DetalleOrden;
import java.math.BigDecimal;

public record DetalleOrdenResponse(Long productoId, String codigo, String producto, int cantidad,
                                   BigDecimal costoUnitario, BigDecimal subtotal) {

    public static DetalleOrdenResponse from(DetalleOrden detalle) {
        return new DetalleOrdenResponse(
                detalle.getProducto().getId(),
                detalle.getProducto().getCodigo(),
                detalle.getProducto().getNombre(),
                detalle.getCantidad(),
                detalle.getCostoUnitario(),
                detalle.getSubtotal());
    }
}
