package co.edu.udea.canastaverde.application.dto.response;

import co.edu.udea.canastaverde.domain.entity.AlertaStock;
import co.edu.udea.canastaverde.domain.entity.Inventario;
import co.edu.udea.canastaverde.domain.entity.OrdenCompra;
import co.edu.udea.canastaverde.domain.entity.enums.EstadoAlerta;
import java.time.LocalDateTime;
import java.util.Optional;

public record AlertaStockResponse(Long id, LocalDateTime fecha, EstadoAlerta estado, int stockRegistrado,
                                  Long inventarioId, Long productoId, String producto, Long sucursalId,
                                  String sucursal, int stockActual, int stockMinimo, int cantidadSugerida,
                                  Long ordenCompraId) {

    public static AlertaStockResponse from(AlertaStock alerta, int factorReposicion) {
        Inventario inventario = alerta.getInventario();
        return new AlertaStockResponse(
                alerta.getId(),
                alerta.getFecha(),
                alerta.getEstado(),
                alerta.getStockRegistrado(),
                inventario.getId(),
                inventario.getProducto().getId(),
                inventario.getProducto().getNombre(),
                inventario.getSucursal().getId(),
                inventario.getSucursal().getNombre(),
                inventario.getStockActual(),
                inventario.getStockMinimo(),
                inventario.cantidadSugeridaReposicion(factorReposicion),
                Optional.ofNullable(alerta.getOrdenCompra()).map(OrdenCompra::getId).orElse(null));
    }
}
