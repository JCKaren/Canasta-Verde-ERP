package co.edu.udea.canastaverde.application.dto.response;

import co.edu.udea.canastaverde.domain.repository.projection.ProductoVendido;
import java.math.BigDecimal;

public record ProductoTopResponse(Long productoId, String codigo, String producto, Long unidades, BigDecimal total) {

    public static ProductoTopResponse from(ProductoVendido vendido) {
        return new ProductoTopResponse(vendido.id(), vendido.codigo(), vendido.nombre(), vendido.unidades(),
                vendido.total());
    }
}
