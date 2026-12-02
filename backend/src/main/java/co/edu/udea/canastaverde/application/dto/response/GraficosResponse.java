package co.edu.udea.canastaverde.application.dto.response;

import co.edu.udea.canastaverde.application.kpi.Granularidad;
import java.util.List;

public record GraficosResponse(List<SerieResponse> ventasPorSucursal,
                               Granularidad granularidad,
                               List<SerieResponse> ventasPorPeriodo,
                               List<SerieResponse> ventasPorCategoria,
                               List<ProductoTopResponse> productosMasVendidos) {
}
