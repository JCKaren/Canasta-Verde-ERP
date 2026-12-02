package co.edu.udea.canastaverde.domain.config;

import java.math.BigDecimal;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "business")
public record BusinessProperties(String zonaHoraria, Rotacion rotacion, Metas metas, Consultas consultas,
                                 Reposicion reposicion, Dashboard dashboard, Auditoria auditoria) {

    public record Rotacion(int umbralUnidades, int ventanaDias, int maximoListado) {
    }

    public record Metas(BigDecimal crecimientoVentas, BigDecimal margenBruto, BigDecimal agotamientoMaximo,
                        BigDecimal bajaRotacionMaxima, BigDecimal cumplimientoPedidos, BigDecimal clientesRecurrentes) {
    }

    public record Consultas(int maximoDiasPeriodo, int diasVentas, int diasBitacora) {
    }

    public record Reposicion(int factorStockMinimo) {
    }

    public record Dashboard(int topProductos, int maximoDiasGranularidadDiaria, int maximoDiasGranularidadSemanal) {
    }

    public record Auditoria(int longitudMaximaDetalle) {
    }
}
