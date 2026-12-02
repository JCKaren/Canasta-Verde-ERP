package co.edu.udea.canastaverde.application.kpi.impl;

import co.edu.udea.canastaverde.application.kpi.AbstractKpiCalculator;
import co.edu.udea.canastaverde.application.kpi.Comparacion;
import co.edu.udea.canastaverde.application.kpi.KpiContexto;
import co.edu.udea.canastaverde.application.kpi.KpiDefinicion;
import co.edu.udea.canastaverde.application.kpi.Medicion;
import co.edu.udea.canastaverde.application.kpi.Porcentajes;
import co.edu.udea.canastaverde.domain.config.BusinessProperties;
import co.edu.udea.canastaverde.domain.repository.VentaConfirmadaRepository;
import co.edu.udea.canastaverde.domain.repository.projection.ResumenVentas;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class VentasTotalesKpiCalculator extends AbstractKpiCalculator {

    private static final KpiDefinicion DEFINICION = new KpiDefinicion(
            "KPI-1",
            "Ventas totales",
            "Valor total vendido en el periodo",
            "Σ subtotal de DETALLE_VENTA de ventas en estado CONFIRMADA",
            "Periodo seleccionado comparado con el periodo anterior de igual duración",
            "VENTA, DETALLE_VENTA",
            "COP");

    private final VentaConfirmadaRepository ventaConfirmadaRepository;
    private final BusinessProperties properties;

    @Override
    public int orden() {
        return 1;
    }

    @Override
    protected KpiDefinicion definicion() {
        return DEFINICION;
    }

    @Override
    protected BigDecimal meta() {
        return properties.metas().crecimientoVentas();
    }

    @Override
    protected Comparacion comparacion() {
        return Comparacion.MAYOR_O_IGUAL;
    }

    @Override
    protected String descripcionMeta() {
        return "Crecer " + super.descripcionMeta() + " frente al periodo anterior";
    }

    @Override
    protected Medicion medir(KpiContexto contexto) {
        ResumenVentas actual = resumir(contexto);
        ResumenVentas anterior = resumir(contexto.periodoAnterior());
        BigDecimal crecimiento = Porcentajes.variacion(actual.ventas(), anterior.ventas());
        Map<String, Object> detalle = new LinkedHashMap<>();
        detalle.put("numeroVentas", actual.numeroVentas());
        detalle.put("ticketPromedio", ticketPromedio(actual));
        detalle.put("ventasPeriodoAnterior", anterior.ventas());
        detalle.put("crecimientoPorcentual", crecimiento);
        return new Medicion(actual.ventas(), crecimiento, detalle);
    }

    @Override
    protected String accionSugerida() {
        return "Revise las sucursales y categorías con menor venta y evalúe promociones.";
    }

    private ResumenVentas resumir(KpiContexto contexto) {
        return ventaConfirmadaRepository.resumir(contexto.inicio(), contexto.finExclusivo(),
                contexto.sucursalId(), contexto.categoriaId());
    }

    private BigDecimal ticketPromedio(ResumenVentas resumen) {
        if (resumen.numeroVentas() == 0) {
            return BigDecimal.ZERO;
        }
        return resumen.ventas().divide(BigDecimal.valueOf(resumen.numeroVentas()), 2, RoundingMode.HALF_UP);
    }
}
