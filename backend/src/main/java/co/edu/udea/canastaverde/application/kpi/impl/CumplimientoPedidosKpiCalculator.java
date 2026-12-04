package co.edu.udea.canastaverde.application.kpi.impl;

import co.edu.udea.canastaverde.application.kpi.AbstractKpiCalculator;
import co.edu.udea.canastaverde.application.kpi.Comparacion;
import co.edu.udea.canastaverde.application.kpi.KpiContexto;
import co.edu.udea.canastaverde.application.kpi.KpiDefinicion;
import co.edu.udea.canastaverde.application.kpi.Medicion;
import co.edu.udea.canastaverde.application.kpi.Porcentajes;
import co.edu.udea.canastaverde.domain.config.BusinessProperties;
import co.edu.udea.canastaverde.domain.entity.OrdenCompra;
import co.edu.udea.canastaverde.domain.entity.enums.EstadoOrden;
import co.edu.udea.canastaverde.domain.repository.OrdenCompraRepository;
import co.edu.udea.canastaverde.domain.repository.specification.Filtros;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CumplimientoPedidosKpiCalculator extends AbstractKpiCalculator {

    private static final String FECHA_ESPERADA = "fechaEsperada";

    private static final KpiDefinicion DEFINICION = new KpiDefinicion(
            "KPI-5",
            "Cumplimiento de pedidos",
            "Porcentaje de órdenes de compra que el proveedor entregó a tiempo",
            "Órdenes RECIBIDAS con fecha_recepcion ≤ fecha_esperada / órdenes no canceladas con fecha_esperada en el periodo × 100",
            "Periodo seleccionado hasta la fecha de corte (solo órdenes que ya debían entregarse)",
            "ORDEN_COMPRA",
            "%");

    private final OrdenCompraRepository ordenCompraRepository;
    private final BusinessProperties properties;

    @Override
    public int orden() {
        return 5;
    }

    @Override
    protected KpiDefinicion definicion() {
        return DEFINICION;
    }

    @Override
    protected BigDecimal meta() {
        return properties.metas().cumplimientoPedidos();
    }

    @Override
    protected Comparacion comparacion() {
        return Comparacion.MAYOR_O_IGUAL;
    }

    @Override
    protected Medicion medir(KpiContexto contexto) {
        LocalDate hasta = contexto.fechaCorte();
        Specification<OrdenCompra> vencidas = Specification.allOf(
                Filtros.distinto("estado", EstadoOrden.CANCELADA),
                Filtros.desde(FECHA_ESPERADA, contexto.desde()),
                Filtros.hasta(FECHA_ESPERADA, hasta),
                Filtros.igual("sucursal.id", contexto.sucursalId()));
        long total = ordenCompraRepository.count(vencidas);
        long aTiempo = ordenCompraRepository.count(vencidas.and(Specification.allOf(
                Filtros.igual("estado", EstadoOrden.RECIBIDA),
                Filtros.menorOIgualQueCampo("fechaRecepcion", FECHA_ESPERADA))));
        Map<String, Object> detalle = new LinkedHashMap<>();
        detalle.put("ordenesQueDebianEntregarse", total);
        detalle.put("ordenesEntregadasATiempo", aTiempo);
        detalle.put("fechaCorte", hasta);
        return Medicion.de(Porcentajes.calcular(aTiempo, total), detalle);
    }

    @Override
    protected String accionSugerida() {
        return "Revise con los proveedores incumplidos sus tiempos de entrega y considere proveedores alternos.";
    }
}
