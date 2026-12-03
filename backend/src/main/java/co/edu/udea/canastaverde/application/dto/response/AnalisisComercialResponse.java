package co.edu.udea.canastaverde.application.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Resultado del agente analista comercial. Las cifras salen de la misma vista que usa el dashboard
 * ({@code v_venta_confirmada}), por lo que se pueden contrastar filtrando el dashboard con el mismo periodo.
 */
public record AnalisisComercialResponse(String agente,
                                        LocalDate fechaInicio,
                                        LocalDate fechaFin,
                                        LocalDate fechaInicioAnterior,
                                        LocalDate fechaFinAnterior,
                                        Long sucursalId,
                                        Resumen resumen,
                                        List<VariacionSucursal> ventasPorSucursal,
                                        List<SerieResponse> ventasPorCategoria,
                                        List<TendenciaProducto> productosEnAlza,
                                        List<TendenciaProducto> productosEnBaja,
                                        List<String> criterios,
                                        AnalisisIa analisis,
                                        LocalDateTime generadoEn) {

    public record Resumen(BigDecimal ventas, BigDecimal ventasAnterior, BigDecimal crecimientoPorcentaje,
                          long numeroVentas, BigDecimal ticketPromedio, BigDecimal margenBrutoPorcentaje) {
    }

    public record VariacionSucursal(Long sucursalId, String sucursal, BigDecimal ventas, BigDecimal ventasAnterior,
                                    BigDecimal variacionPorcentaje) {
    }
}
