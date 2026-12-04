package co.edu.udea.canastaverde.application.dto.response;

import co.edu.udea.canastaverde.domain.entity.Producto;
import java.math.BigDecimal;

public record ProductoResponse(Long id, String codigo, String nombre, Long categoriaId, String categoria,
                               Long proveedorId, String proveedor, BigDecimal costoUnitario,
                               BigDecimal precioVenta, BigDecimal margenUnitario, String imagenUrl,
                               boolean activo) {

    public static ProductoResponse from(Producto producto) {
        return new ProductoResponse(
                producto.getId(),
                producto.getCodigo(),
                producto.getNombre(),
                producto.getCategoria().getId(),
                producto.getCategoria().getNombre(),
                producto.getProveedor().getId(),
                producto.getProveedor().getRazonSocial(),
                producto.getCostoUnitario(),
                producto.getPrecioVenta(),
                producto.calcularMargenUnitario(),
                producto.getImagenUrl(),
                producto.isActivo());
    }
}
