package co.edu.udea.canastaverde.application.ia.chatbot;

import static co.edu.udea.canastaverde.application.ia.Herramienta.entero;
import static co.edu.udea.canastaverde.application.ia.Herramienta.objeto;
import static co.edu.udea.canastaverde.application.ia.Herramienta.opciones;
import static co.edu.udea.canastaverde.application.ia.Herramienta.texto;

import co.edu.udea.canastaverde.application.dto.request.DashboardFiltro;
import co.edu.udea.canastaverde.application.dto.response.DashboardResponse;
import co.edu.udea.canastaverde.application.dto.response.InventarioResponse;
import co.edu.udea.canastaverde.application.dto.response.KpiResponse;
import co.edu.udea.canastaverde.application.dto.response.OrdenCompraResponse;
import co.edu.udea.canastaverde.application.dto.response.PaginaResponse;
import co.edu.udea.canastaverde.application.ia.Herramienta;
import co.edu.udea.canastaverde.application.ia.agente.AgenteComercial;
import co.edu.udea.canastaverde.application.ia.agente.AgenteInventario;
import co.edu.udea.canastaverde.application.service.DashboardService;
import co.edu.udea.canastaverde.application.service.InventarioService;
import co.edu.udea.canastaverde.application.service.OrdenCompraService;
import co.edu.udea.canastaverde.domain.config.IaProperties;
import co.edu.udea.canastaverde.domain.entity.enums.EstadoOrden;
import co.edu.udea.canastaverde.domain.exception.BusinessRuleException;
import co.edu.udea.canastaverde.domain.repository.CategoriaRepository;
import co.edu.udea.canastaverde.domain.repository.SucursalRepository;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/**
 * Funciones de negocio que el chatbot puede invocar. Cada una llama a un servicio ya existente del ERP,
 * por lo que respeta los mismos permisos (por ejemplo, un administrador solo ve su sucursal).
 */
@Component
@RequiredArgsConstructor
public class HerramientasChatbot {

    private static final String FECHA_INICIO = "fechaInicio";
    private static final String FECHA_FIN = "fechaFin";
    private static final String SUCURSAL_ID = "sucursalId";
    private static final String CATEGORIA_ID = "categoriaId";
    private static final String TEXTO = "texto";
    private static final String ESTADO = "estado";
    private static final String NOMBRE = "nombre";

    private final DashboardService dashboardService;
    private final InventarioService inventarioService;
    private final OrdenCompraService ordenCompraService;
    private final SucursalRepository sucursalRepository;
    private final CategoriaRepository categoriaRepository;
    private final AgenteComercial agenteComercial;
    private final AgenteInventario agenteInventario;
    private final IaProperties properties;

    public List<Herramienta> todas() {
        return List.of(
                new Herramienta("listar_sucursales_y_categorias",
                        "Lista las sucursales y categorías con su id. Úsala para convertir un nombre (p. ej. 'Bello', 'Lácteos') en el id que piden las demás funciones.",
                        null,
                        argumentos -> catalogos()),
                new Herramienta("consultar_kpis",
                        "Calcula los 6 KPI del dashboard (ventas totales, margen bruto, nivel de agotamiento, productos de baja rotación, cumplimiento de pedidos, clientes recurrentes) con su valor, meta, cumplimiento e interpretación. Por defecto usa el mes en curso.",
                        objeto(filtroPeriodo(true)),
                        argumentos -> kpis(argumentos)),
                new Herramienta("resumen_ventas",
                        "Ventas confirmadas del periodo: total por sucursal (ordenado de mayor a menor), por categoría, por día/semana/mes y top 10 de productos más vendidos con unidades y valor. Úsala para preguntas como productos más vendidos o sucursal con menos ventas.",
                        objeto(filtroPeriodo(true)),
                        argumentos -> ventas(argumentos)),
                new Herramienta("tendencias_productos",
                        "Compara las unidades vendidas por producto en el periodo frente al periodo anterior de igual duración y clasifica cada producto como CRECIENTE, ESTABLE, DECRECIENTE, NUEVO o SIN_VENTAS. Por defecto, últimos 30 días.",
                        objeto(filtroPeriodo(false)),
                        argumentos -> agenteComercial.tendencias(fecha(argumentos, FECHA_INICIO),
                                fecha(argumentos, FECHA_FIN), id(argumentos, SUCURSAL_ID))),
                new Herramienta("productos_riesgo_agotamiento",
                        "Inventario con stock actual por debajo del stock mínimo (incluye agotados) por sucursal. Responde '¿qué productos están en riesgo de agotamiento?'.",
                        objeto(sucursalYCategoria()),
                        argumentos -> limitar(inventarioService.buscar(id(argumentos, SUCURSAL_ID),
                                id(argumentos, CATEGORIA_ID), true, null))),
                new Herramienta("buscar_inventario",
                        "Busca existencias de un producto por nombre o código en las sucursales.",
                        objeto(Map.of(
                                TEXTO, texto("Nombre o código del producto, p. ej. 'leche'"),
                                SUCURSAL_ID, entero("Id de la sucursal (opcional)")), TEXTO),
                        argumentos -> limitar(inventarioService.buscar(id(argumentos, SUCURSAL_ID), null, false,
                                textoObligatorio(argumentos, TEXTO)))),
                new Herramienta("ordenes_compra",
                        "Órdenes de compra a proveedores con su proveedor, sucursal, estado, fecha esperada y total. Para 'pedidos pendientes' consulte los estados PENDIENTE (sin aprobar) y APROBADA (aprobada, aún no recibida).",
                        objeto(Map.of(
                                ESTADO, opciones("Estado de la orden", "PENDIENTE", "APROBADA", "RECIBIDA", "CANCELADA"),
                                SUCURSAL_ID, entero("Id de la sucursal (opcional)"))),
                        argumentos -> ordenes(argumentos)),
                new Herramienta("recomendar_reposicion",
                        "Ejecuta el agente analista de inventario: prioriza los productos bajo el mínimo combinando el stock con la tendencia de ventas del agente comercial y sugiere cantidades. Úsala para '¿qué debo reponer primero?'.",
                        objeto(sucursalYCategoria()),
                        argumentos -> agenteInventario.priorizar(id(argumentos, SUCURSAL_ID),
                                id(argumentos, CATEGORIA_ID))));
    }

    private Map<String, Object> catalogos() {
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("sucursales", sucursalRepository.findByActivaTrueOrderByNombre().stream()
                .map(s -> fila("id", s.getId(), NOMBRE, s.getNombre(), "ciudad", s.getCiudad()))
                .toList());
        datos.put("categorias", categoriaRepository.findAll(Sort.by(NOMBRE)).stream()
                .map(c -> fila("id", c.getId(), NOMBRE, c.getNombre()))
                .toList());
        return datos;
    }

    private static Map<String, Object> fila(Object... claveValor) {
        Map<String, Object> fila = new LinkedHashMap<>();
        for (int i = 0; i < claveValor.length; i += 2) {
            fila.put((String) claveValor[i], claveValor[i + 1]);
        }
        return fila;
    }

    private List<Map<String, Object>> kpis(JsonNode argumentos) {
        return dashboardService.calcularKpis(filtro(argumentos)).stream()
                .map(HerramientasChatbot::resumirKpi)
                .toList();
    }

    private static Map<String, Object> resumirKpi(KpiResponse kpi) {
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("codigo", kpi.codigo());
        datos.put(NOMBRE, kpi.nombre());
        datos.put("valor", kpi.valor());
        datos.put("unidad", kpi.unidad());
        datos.put("meta", kpi.meta());
        datos.put("cumpleMeta", kpi.cumpleMeta());
        datos.put("periodo", kpi.periodo());
        datos.put("formula", kpi.formula());
        datos.put("interpretacion", kpi.interpretacion());
        datos.put("detalle", kpi.detalle());
        return datos;
    }

    private Map<String, Object> ventas(JsonNode argumentos) {
        DashboardResponse dashboard = dashboardService.generar(filtro(argumentos));
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("filtro", dashboard.filtro());
        datos.put("ventasPorSucursal", dashboard.graficos().ventasPorSucursal());
        datos.put("ventasPorCategoria", dashboard.graficos().ventasPorCategoria());
        datos.put("granularidad", dashboard.graficos().granularidad());
        datos.put("ventasPorPeriodo", dashboard.graficos().ventasPorPeriodo());
        datos.put("productosMasVendidos", dashboard.graficos().productosMasVendidos());
        return datos;
    }

    private Map<String, Object> ordenes(JsonNode argumentos) {
        EstadoOrden estado = argumentos.hasNonNull(ESTADO)
                ? EstadoOrden.valueOf(argumentos.get(ESTADO).asString().toUpperCase())
                : null;
        PaginaResponse<OrdenCompraResponse> pagina = ordenCompraService.buscar(estado, null,
                id(argumentos, SUCURSAL_ID),
                PageRequest.of(0, properties.chatbot().maximoResultados(), Sort.by(Sort.Direction.DESC, "fechaCreacion")));
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("totalOrdenes", pagina.totalElementos());
        datos.put("mostradas", pagina.contenido().size());
        datos.put("ordenes", pagina.contenido().stream().map(orden -> {
            Map<String, Object> fila = new LinkedHashMap<>();
            fila.put("id", orden.id());
            fila.put("proveedor", orden.proveedor());
            fila.put("sucursal", orden.sucursal());
            fila.put(ESTADO, orden.estado());
            fila.put("origen", orden.origen());
            fila.put("fechaCreacion", orden.fechaCreacion());
            fila.put("fechaEsperada", orden.fechaEsperada());
            fila.put("fechaRecepcion", orden.fechaRecepcion());
            fila.put("total", orden.total());
            return fila;
        }).toList());
        return datos;
    }

    private Map<String, Object> limitar(List<InventarioResponse> inventario) {
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("totalRegistros", inventario.size());
        datos.put("registros", inventario.stream().limit(properties.chatbot().maximoResultados()).toList());
        return datos;
    }

    private DashboardFiltro filtro(JsonNode argumentos) {
        return new DashboardFiltro(fecha(argumentos, FECHA_INICIO), fecha(argumentos, FECHA_FIN),
                id(argumentos, SUCURSAL_ID), id(argumentos, CATEGORIA_ID), null);
    }

    private static Map<String, Object> filtroPeriodo(boolean conCategoria) {
        Map<String, Object> propiedades = new LinkedHashMap<>();
        propiedades.put(FECHA_INICIO, texto("Fecha inicial en formato AAAA-MM-DD (opcional)"));
        propiedades.put(FECHA_FIN, texto("Fecha final en formato AAAA-MM-DD (opcional)"));
        propiedades.put(SUCURSAL_ID, entero("Id de la sucursal (opcional, por defecto todas)"));
        if (conCategoria) {
            propiedades.put(CATEGORIA_ID, entero("Id de la categoría (opcional, por defecto todas)"));
        }
        return propiedades;
    }

    private static Map<String, Object> sucursalYCategoria() {
        return Map.of(
                SUCURSAL_ID, entero("Id de la sucursal (opcional, por defecto todas)"),
                CATEGORIA_ID, entero("Id de la categoría (opcional)"));
    }

    LocalDate fecha(JsonNode argumentos, String campo) {
        if (!argumentos.hasNonNull(campo) || argumentos.get(campo).asString().isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(argumentos.get(campo).asString());
        } catch (DateTimeParseException e) {
            throw new BusinessRuleException(properties.chatbot().mensaje().fechaInvalida()
                    .formatted(argumentos.get(campo).asString()));
        }
    }

    Long id(JsonNode argumentos, String campo) {
        if (!argumentos.hasNonNull(campo)) {
            return null;
        }
        JsonNode valor = argumentos.get(campo);
        if (valor.isNumber()) {
            return valor.asLong();
        }
        try {
            return Long.valueOf(valor.asString().trim());
        } catch (NumberFormatException e) {
            throw new BusinessRuleException(properties.chatbot().mensaje().idInvalido()
                    .formatted(valor.asString(), campo));
        }
    }

    private String textoObligatorio(JsonNode argumentos, String campo) {
        if (!argumentos.hasNonNull(campo) || argumentos.get(campo).asString().isBlank()) {
            throw new BusinessRuleException(properties.chatbot().mensaje().parametroFaltante().formatted(campo));
        }
        return argumentos.get(campo).asString().trim();
    }
}
