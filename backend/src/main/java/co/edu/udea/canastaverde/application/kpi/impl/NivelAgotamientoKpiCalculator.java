package co.edu.udea.canastaverde.application.kpi.impl;

import co.edu.udea.canastaverde.application.kpi.AbstractKpiCalculator;
import co.edu.udea.canastaverde.application.kpi.Comparacion;
import co.edu.udea.canastaverde.application.kpi.KpiContexto;
import co.edu.udea.canastaverde.application.kpi.KpiDefinicion;
import co.edu.udea.canastaverde.application.kpi.Medicion;
import co.edu.udea.canastaverde.application.kpi.Porcentajes;
import co.edu.udea.canastaverde.domain.config.BusinessProperties;
import co.edu.udea.canastaverde.domain.entity.Inventario;
import co.edu.udea.canastaverde.domain.repository.InventarioRepository;
import co.edu.udea.canastaverde.domain.repository.specification.Filtros;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NivelAgotamientoKpiCalculator extends AbstractKpiCalculator {

    private static final KpiDefinicion DEFINICION = new KpiDefinicion(
            "KPI-3",
            "Nivel de agotamiento",
            "Porcentaje de registros de inventario de productos activos sin existencias",
            "Registros con stock_actual = 0 / registros de inventario de productos activos × 100",
            "Corte actual (foto del momento)",
            "INVENTARIO, PRODUCTO",
            "%");

    private final InventarioRepository inventarioRepository;
    private final BusinessProperties properties;

    @Override
    public int orden() {
        return 3;
    }

    @Override
    protected KpiDefinicion definicion() {
        return DEFINICION;
    }

    @Override
    protected BigDecimal meta() {
        return properties.metas().agotamientoMaximo();
    }

    @Override
    protected Comparacion comparacion() {
        return Comparacion.MENOR_O_IGUAL;
    }

    @Override
    protected Medicion medir(KpiContexto contexto) {
        Specification<Inventario> activos = Specification.allOf(
                Filtros.igual("producto.activo", true),
                Filtros.igual("sucursal.id", contexto.sucursalId()),
                Filtros.igual("producto.categoria.id", contexto.categoriaId()));
        long total = inventarioRepository.count(activos);
        long agotados = inventarioRepository.count(activos.and(Filtros.igual("stockActual", 0)));
        Map<String, Object> detalle = new LinkedHashMap<>();
        detalle.put("registrosInventario", total);
        detalle.put("registrosAgotados", agotados);
        return Medicion.de(Porcentajes.calcular(agotados, total), detalle);
    }

    @Override
    protected String accionSugerida() {
        return "Atienda las alertas de stock abiertas y genere órdenes de compra para los productos agotados.";
    }
}
