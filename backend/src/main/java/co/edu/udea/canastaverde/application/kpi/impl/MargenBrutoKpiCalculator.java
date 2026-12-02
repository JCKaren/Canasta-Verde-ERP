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
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MargenBrutoKpiCalculator extends AbstractKpiCalculator {

    private static final KpiDefinicion DEFINICION = new KpiDefinicion(
            "KPI-2",
            "Margen bruto",
            "Porcentaje de las ventas que queda después de restar el costo de los productos vendidos",
            "(Σ subtotal − Σ cantidad × costo_unitario) / Σ subtotal × 100",
            "Periodo seleccionado",
            "DETALLE_VENTA, VENTA",
            "%");

    private final VentaConfirmadaRepository ventaConfirmadaRepository;
    private final BusinessProperties properties;

    @Override
    public int orden() {
        return 2;
    }

    @Override
    protected KpiDefinicion definicion() {
        return DEFINICION;
    }

    @Override
    protected BigDecimal meta() {
        return properties.metas().margenBruto();
    }

    @Override
    protected Comparacion comparacion() {
        return Comparacion.MAYOR_O_IGUAL;
    }

    @Override
    protected Medicion medir(KpiContexto contexto) {
        ResumenVentas resumen = ventaConfirmadaRepository.resumir(contexto.inicio(),
                contexto.finExclusivo(), contexto.sucursalId(), contexto.categoriaId());
        BigDecimal utilidad = resumen.ventas().subtract(resumen.costo());
        Map<String, Object> detalle = new LinkedHashMap<>();
        detalle.put("ventas", resumen.ventas());
        detalle.put("costoProductosVendidos", resumen.costo());
        detalle.put("utilidadBruta", utilidad);
        return Medicion.de(Porcentajes.calcular(utilidad, resumen.ventas()), detalle);
    }

    @Override
    protected String accionSugerida() {
        return "Revise precios de venta y negocie costos con los proveedores de mayor participación.";
    }
}
