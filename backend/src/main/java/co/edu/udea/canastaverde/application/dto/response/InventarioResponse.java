package co.edu.udea.canastaverde.application.dto.response;

import co.edu.udea.canastaverde.domain.entity.Inventario;
import java.time.LocalDateTime;

public record InventarioResponse(Long id, Long productoId, String codigo, String producto, String categoria,
                                 Long sucursalId, String sucursal, int stockActual, int stockMinimo,
                                 boolean bajoMinimo, boolean agotado, LocalDateTime fechaActualizacion) {

    public static InventarioResponse from(Inventario inventario) {
        return new InventarioResponse(
                inventario.getId(),
                inventario.getProducto().getId(),
                inventario.getProducto().getCodigo(),
                inventario.getProducto().getNombre(),
                inventario.getProducto().getCategoria().getNombre(),
                inventario.getSucursal().getId(),
                inventario.getSucursal().getNombre(),
                inventario.getStockActual(),
                inventario.getStockMinimo(),
                inventario.estaBajoMinimo(),
                inventario.estaAgotado(),
                inventario.getFechaActualizacion());
    }
}
