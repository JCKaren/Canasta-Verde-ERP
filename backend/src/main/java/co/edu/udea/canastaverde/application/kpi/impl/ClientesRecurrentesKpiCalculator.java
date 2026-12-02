package co.edu.udea.canastaverde.application.kpi.impl;

import co.edu.udea.canastaverde.application.kpi.AbstractKpiCalculator;
import co.edu.udea.canastaverde.application.kpi.Comparacion;
import co.edu.udea.canastaverde.application.kpi.KpiContexto;
import co.edu.udea.canastaverde.application.kpi.KpiDefinicion;
import co.edu.udea.canastaverde.application.kpi.Medicion;
import co.edu.udea.canastaverde.application.kpi.Porcentajes;
import co.edu.udea.canastaverde.domain.config.BusinessProperties;
import co.edu.udea.canastaverde.domain.repository.VentaConfirmadaRepository;
import co.edu.udea.canastaverde.domain.repository.projection.ComprasCliente;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ClientesRecurrentesKpiCalculator extends AbstractKpiCalculator {

    private static final KpiDefinicion DEFINICION = new KpiDefinicion(
            "KPI-6",
            "Clientes recurrentes",
            "Clientes registrados con más de una compra en el periodo",
            "Conteo de id_cliente con más de 1 venta CONFIRMADA (también como % de los clientes que compraron)",
            "Periodo seleccionado",
            "VENTA, CLIENTE",
            "clientes");

    private final VentaConfirmadaRepository ventaConfirmadaRepository;
    private final BusinessProperties properties;

    @Override
    public int orden() {
        return 6;
    }

    @Override
    protected KpiDefinicion definicion() {
        return DEFINICION;
    }

    @Override
    protected BigDecimal meta() {
        return properties.metas().clientesRecurrentes();
    }

    @Override
    protected Comparacion comparacion() {
        return Comparacion.MAYOR_O_IGUAL;
    }

    @Override
    protected String descripcionMeta() {
        return super.descripcionMeta() + " de los clientes que compraron";
    }

    @Override
    protected Medicion medir(KpiContexto contexto) {
        List<ComprasCliente> compras = ventaConfirmadaRepository.comprasPorCliente(contexto.inicio(),
                contexto.finExclusivo(), contexto.sucursalId(), contexto.categoriaId());
        long recurrentes = compras.stream().filter(cliente -> cliente.compras() > 1).count();
        BigDecimal porcentaje = Porcentajes.calcular(recurrentes, compras.size());
        Map<String, Object> detalle = new LinkedHashMap<>();
        detalle.put("clientesConCompra", compras.size());
        detalle.put("porcentajeRecurrentes", porcentaje);
        BigDecimal valor = compras.isEmpty() ? null : BigDecimal.valueOf(recurrentes);
        return new Medicion(valor, porcentaje, detalle);
    }

    @Override
    protected String accionSugerida() {
        return "Impulse programas de fidelización y el registro del cliente en caja.";
    }
}
