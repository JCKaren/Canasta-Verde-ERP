package co.edu.udea.canastaverde.application.kpi.impl;

import co.edu.udea.canastaverde.application.kpi.AbstractKpiCalculator;
import co.edu.udea.canastaverde.application.kpi.Comparacion;
import co.edu.udea.canastaverde.application.kpi.KpiContexto;
import co.edu.udea.canastaverde.application.kpi.KpiDefinicion;
import co.edu.udea.canastaverde.application.kpi.Medicion;
import co.edu.udea.canastaverde.application.kpi.Porcentajes;
import co.edu.udea.canastaverde.domain.config.BusinessProperties;
import co.edu.udea.canastaverde.domain.repository.InventarioRepository;
import co.edu.udea.canastaverde.domain.repository.VentaConfirmadaRepository;
import co.edu.udea.canastaverde.domain.repository.projection.StockProducto;
import co.edu.udea.canastaverde.domain.repository.projection.UnidadesProducto;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BajaRotacionKpiCalculator extends AbstractKpiCalculator {

    private static final KpiDefinicion DEFINICION = new KpiDefinicion(
            "KPI-4",
            "Productos de baja rotación",
            "Productos con existencias que vendieron menos del umbral en la ventana de análisis",
            "Conteo de productos con stock_actual > 0 y unidades vendidas < umbral en los últimos N días",
            "Ventana móvil que termina en la fecha de corte del filtro",
            "INVENTARIO, DETALLE_VENTA, VENTA",
            "productos");

    private final InventarioRepository inventarioRepository;
    private final VentaConfirmadaRepository ventaConfirmadaRepository;
    private final BusinessProperties properties;

    @Override
    public int orden() {
        return 4;
    }

    @Override
    protected KpiDefinicion definicion() {
        return DEFINICION;
    }

    @Override
    protected BigDecimal meta() {
        return properties.metas().bajaRotacionMaxima();
    }

    @Override
    protected Comparacion comparacion() {
        return Comparacion.MENOR_O_IGUAL;
    }

    @Override
    protected String descripcionMeta() {
        return super.descripcionMeta() + " del catálogo";
    }

    @Override
    protected Medicion medir(KpiContexto contexto) {
        int umbral = properties.rotacion().umbralUnidades();
        int ventana = properties.rotacion().ventanaDias();
        LocalDate corte = contexto.fechaCorte();
        LocalDate inicioVentana = corte.minusDays(ventana - 1L);

        Map<Long, Long> vendidas = ventaConfirmadaRepository.unidadesPorProducto(
                        inicioVentana.atStartOfDay(), corte.plusDays(1).atStartOfDay(),
                        contexto.sucursalId(), contexto.categoriaId())
                .stream()
                .collect(Collectors.toMap(UnidadesProducto::productoId, UnidadesProducto::unidades));

        List<StockProducto> catalogo = inventarioRepository.stockPorProducto(contexto.sucursalId(), contexto.categoriaId());
        List<Map<String, Object>> lentos = catalogo.stream()
                .filter(producto -> producto.stock() > 0)
                .filter(producto -> vendidas.getOrDefault(producto.productoId(), 0L) < umbral)
                .sorted(Comparator.comparing(StockProducto::stock).reversed())
                .map(producto -> describir(producto, vendidas.getOrDefault(producto.productoId(), 0L)))
                .toList();

        BigDecimal porcentaje = Porcentajes.calcular(lentos.size(), catalogo.size());
        Map<String, Object> detalle = new LinkedHashMap<>();
        detalle.put("umbralUnidades", umbral);
        detalle.put("ventanaDias", ventana);
        detalle.put("ventanaDesde", inicioVentana);
        detalle.put("ventanaHasta", corte);
        detalle.put("productosEvaluados", catalogo.size());
        detalle.put("porcentajeCatalogo", porcentaje);
        detalle.put("productos", lentos.stream().limit(properties.rotacion().maximoListado()).toList());
        BigDecimal valor = catalogo.isEmpty() ? null : BigDecimal.valueOf(lentos.size());
        return new Medicion(valor, porcentaje, detalle);
    }

    @Override
    protected String accionSugerida() {
        return "Considere promociones o reducir el stock mínimo de los productos listados.";
    }

    private Map<String, Object> describir(StockProducto producto, long unidadesVendidas) {
        Map<String, Object> descripcion = new LinkedHashMap<>();
        descripcion.put("productoId", producto.productoId());
        descripcion.put("codigo", producto.codigo());
        descripcion.put("nombre", producto.nombre());
        descripcion.put("stock", producto.stock());
        descripcion.put("unidadesVendidas", unidadesVendidas);
        return descripcion;
    }
}
