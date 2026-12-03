package co.edu.udea.canastaverde.application.ia.agente;

import co.edu.udea.canastaverde.application.dto.request.AnalisisInventarioRequest;
import co.edu.udea.canastaverde.application.dto.request.ItemRequest;
import co.edu.udea.canastaverde.application.dto.request.OrdenCompraRequest;
import co.edu.udea.canastaverde.application.dto.request.OrdenesBorradorRequest;
import co.edu.udea.canastaverde.application.dto.response.AnalisisIa;
import co.edu.udea.canastaverde.application.dto.response.AnalisisInventarioResponse;
import co.edu.udea.canastaverde.application.dto.response.AnalisisInventarioResponse.InteraccionAgentes;
import co.edu.udea.canastaverde.application.dto.response.InventarioResponse;
import co.edu.udea.canastaverde.application.dto.response.KpiResponse;
import co.edu.udea.canastaverde.application.dto.response.OrdenCompraResponse;
import co.edu.udea.canastaverde.application.dto.response.RecomendacionReposicion;
import co.edu.udea.canastaverde.application.dto.response.RecomendacionReposicion.Prioridad;
import co.edu.udea.canastaverde.application.dto.response.TendenciaProducto;
import co.edu.udea.canastaverde.application.dto.response.TendenciaProducto.Tendencia;
import co.edu.udea.canastaverde.application.ia.ClienteLlm;
import co.edu.udea.canastaverde.application.ia.MotorConversacional;
import co.edu.udea.canastaverde.application.ia.RegistroIa;
import co.edu.udea.canastaverde.application.ia.agente.AgenteComercial.ConsultaTendencias;
import co.edu.udea.canastaverde.application.kpi.KpiContexto;
import co.edu.udea.canastaverde.application.kpi.impl.BajaRotacionKpiCalculator;
import co.edu.udea.canastaverde.application.service.InventarioService;
import co.edu.udea.canastaverde.application.service.OrdenCompraService;
import co.edu.udea.canastaverde.application.support.PeriodoResolver;
import co.edu.udea.canastaverde.application.support.Recursos;
import co.edu.udea.canastaverde.domain.config.BusinessProperties;
import co.edu.udea.canastaverde.domain.entity.Producto;
import co.edu.udea.canastaverde.domain.exception.BusinessException;
import co.edu.udea.canastaverde.domain.exception.IaNoDisponibleException;
import co.edu.udea.canastaverde.domain.repository.ProductoRepository;
import co.edu.udea.canastaverde.domain.security.SucursalAccessPolicy;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

/**
 * Agente 1 - Analista de inventario (RF-14, RF-16, RF-17).
 * <ol>
 *   <li>Consulta las existencias por debajo del stock mínimo.</li>
 *   <li>Pide al agente comercial la tendencia de ventas de cada producto (interacción entre agentes).</li>
 *   <li>Calcula un puntaje de prioridad y una cantidad sugerida con reglas explícitas.</li>
 *   <li>Identifica los productos de baja rotación con el mismo cálculo del KPI-4 del dashboard.</li>
 *   <li>Pide al modelo de lenguaje que explique las prioridades.</li>
 *   <li>Convierte las recomendaciones que el usuario elija en órdenes de compra PENDIENTES (aprobación humana).</li>
 * </ol>
 */
@Service
@RequiredArgsConstructor
public class AgenteInventario {

    public static final String NOMBRE = "Agente analista de inventario";

    static final int PESO_AGOTADO = 35;
    static final int PESO_DEFICIT = 35;
    static final int UMBRAL_ALTA = 75;
    static final int UMBRAL_MEDIA = 35;
    static final double AJUSTE_ALZA = 1.2;
    private static final int MAXIMO_PARA_IA = 15;

    static final String INSTRUCCION = """
            Eres el Agente Analista de Inventario del ERP de La Canasta Verde, una cadena de supermercados de Medellín.
            Recibes en JSON: las recomendaciones de reposición ya priorizadas por el sistema (puntaje, prioridad,
            cantidad sugerida y motivo), los criterios usados, los productos de baja rotación y la información que
            te entregó el Agente Analista Comercial sobre la tendencia de ventas.
            Reglas:
            - Usa exclusivamente los datos del JSON; no cambies cantidades ni prioridades y no inventes productos.
            - Escribe en español, en texto plano con viñetas (-), máximo 220 palabras.
            - Estructura: "Situación" (cuántos productos están bajo el mínimo y cuántos agotados, sucursales más
              afectadas), "Prioridades de reposición" (los 3 a 5 primeros con su motivo), "Productos de baja
              rotación" (sugiere promoción o no reponer) y "Siguiente paso".
            - Explica en una frase cómo influyó la tendencia de ventas del agente comercial en las prioridades.
            - Si no hay productos bajo el mínimo, dilo explícitamente.
            - Recuerda que las órdenes de compra sugeridas deben ser revisadas y aprobadas por una persona.
            """;

    private final InventarioService inventarioService;
    private final ProductoRepository productoRepository;
    private final OrdenCompraService ordenCompraService;
    private final BajaRotacionKpiCalculator bajaRotacion;
    private final AgenteComercial agenteComercial;
    private final SucursalAccessPolicy sucursalAccessPolicy;
    private final PeriodoResolver periodoResolver;
    private final MotorConversacional motor;
    private final ClienteLlm clienteLlm;
    private final RegistroIa registro;
    private final BusinessProperties properties;
    private final ObjectMapper mapper;
    private final Clock clock;

    public AnalisisInventarioResponse analizar(AnalisisInventarioRequest request) {
        AnalisisInventarioRequest parametros = Optional.ofNullable(request).orElseGet(AnalisisInventarioRequest::vacio);
        try {
            Priorizacion priorizacion = priorizar(parametros.sucursalId(), parametros.categoriaId());
            List<Map<String, Object>> lentos = productosBajaRotacion(priorizacion.sucursalId(), parametros.categoriaId());
            List<String> criterios = criterios();
            AnalisisIa analisis = interpretar(priorizacion, lentos, criterios);

            long altas = priorizacion.recomendaciones().stream().filter(r -> r.prioridad() == Prioridad.ALTA).count();
            registro.exito("ANALISIS_INVENTARIO", NOMBRE,
                    "sucursal=%s recomendaciones=%d prioridadAlta=%d bajaRotacion=%d ia=%s".formatted(
                            texto(priorizacion.sucursalId()), priorizacion.recomendaciones().size(), altas,
                            lentos.size(), analisis.iaDisponible() ? "si" : "no"));
            return new AnalisisInventarioResponse(NOMBRE, priorizacion.sucursalId(), parametros.categoriaId(),
                    criterios, priorizacion.recomendaciones(), lentos, priorizacion.interaccion(), analisis,
                    LocalDateTime.now(clock));
        } catch (BusinessException e) {
            registro.fallo("ANALISIS_INVENTARIO", NOMBRE, e.getMessage());
            throw e;
        }
    }

    /** Parte determinista del agente (sin IA): también la usa el chatbot como herramienta. */
    public Priorizacion priorizar(Long sucursalSolicitada, Long categoriaId) {
        Long sucursalId = sucursalAccessPolicy.resolverFiltro(sucursalSolicitada);
        List<InventarioResponse> bajoMinimo = inventarioService.buscar(sucursalId, categoriaId, true, null);

        // Interacción entre agentes (RF-16): el agente comercial entrega la tendencia de ventas de cada producto
        ConsultaTendencias consulta = agenteComercial.tendenciasRecientes(sucursalId);
        Map<Long, TendenciaProducto> tendencias = consulta.porProducto();

        Map<Long, Producto> productos = productosConProveedor(bajoMinimo.stream()
                .map(InventarioResponse::productoId)
                .collect(Collectors.toSet()));
        int factor = properties.reposicion().factorStockMinimo();
        List<RecomendacionReposicion> recomendaciones = bajoMinimo.stream()
                .map(inventario -> recomendar(inventario, tendencias.get(inventario.productoId()),
                        productos.get(inventario.productoId()), factor))
                .sorted(Comparator.comparingInt(RecomendacionReposicion::puntaje).reversed()
                        .thenComparingInt(RecomendacionReposicion::stockActual))
                .toList();

        InteraccionAgentes interaccion = new InteraccionAgentes(
                AgenteComercial.NOMBRE,
                "Tendencia de unidades vendidas por producto: últimos %d días frente a los %d anteriores"
                        .formatted(properties.rotacion().ventanaDias(), properties.rotacion().ventanaDias()),
                consulta.fechaInicio(), consulta.fechaFin(), consulta.tendencias().size(),
                contar(consulta, Tendencia.CRECIENTE, Tendencia.NUEVO),
                contar(consulta, Tendencia.DECRECIENTE, Tendencia.SIN_VENTAS));
        return new Priorizacion(sucursalId, recomendaciones, interaccion);
    }

    public record Priorizacion(Long sucursalId, List<RecomendacionReposicion> recomendaciones,
                               InteraccionAgentes interaccion) {
    }

    /**
     * Convierte las recomendaciones seleccionadas por el usuario en órdenes de compra PENDIENTES con origen AGENTE,
     * una por proveedor y sucursal. Ninguna se aprueba sola (RF-17).
     */
    @Transactional
    public List<OrdenCompraResponse> crearBorradores(OrdenesBorradorRequest request) {
        try {
            Map<List<Long>, List<ItemRequest>> grupos = new LinkedHashMap<>();
            request.items().forEach(item -> {
                Producto producto = Recursos.obtener(productoRepository::findDetalleById, item.productoId(), "Producto");
                List<Long> clave = List.of(producto.getProveedor().getId(), item.sucursalId());
                grupos.computeIfAbsent(clave, k -> new ArrayList<>())
                        .add(new ItemRequest(item.productoId(), item.cantidad()));
            });
            List<OrdenCompraResponse> ordenes = grupos.entrySet().stream()
                    .map(grupo -> ordenCompraService.crearDesdeAgente(new OrdenCompraRequest(
                            grupo.getKey().get(0), grupo.getKey().get(1), null, grupo.getValue())))
                    .toList();
            registro.exito("GENERAR_BORRADORES_OC", NOMBRE, "ordenes=%s estado=PENDIENTE (requieren aprobación)"
                    .formatted(ordenes.stream().map(o -> String.valueOf(o.id())).collect(Collectors.joining(","))));
            return ordenes;
        } catch (BusinessException e) {
            registro.fallo("GENERAR_BORRADORES_OC", NOMBRE, e.getMessage());
            throw e;
        }
    }

    static int puntaje(int stockActual, int stockMinimo, Tendencia tendencia) {
        int puntos = stockActual <= 0 ? PESO_AGOTADO : 0;
        if (stockMinimo > 0) {
            double deficit = Math.max(0, stockMinimo - stockActual) / (double) stockMinimo;
            puntos += (int) Math.round(Math.min(deficit, 1) * PESO_DEFICIT);
        }
        puntos += switch (tendencia == null ? Tendencia.SIN_VENTAS : tendencia) {
            case CRECIENTE -> 30;
            case NUEVO -> 25;
            case ESTABLE -> 20;
            case DECRECIENTE -> 10;
            case SIN_VENTAS -> 0;
        };
        return Math.min(puntos, 100);
    }

    static Prioridad prioridad(int puntaje) {
        if (puntaje >= UMBRAL_ALTA) {
            return Prioridad.ALTA;
        }
        return puntaje >= UMBRAL_MEDIA ? Prioridad.MEDIA : Prioridad.BAJA;
    }

    static int cantidadSugerida(int stockActual, int stockMinimo, int factor, Tendencia tendencia) {
        int base = Math.max(stockMinimo * factor - stockActual, 1);
        if (tendencia == Tendencia.CRECIENTE || tendencia == Tendencia.NUEVO) {
            return (int) Math.ceil(base * AJUSTE_ALZA);
        }
        if (tendencia == null || tendencia == Tendencia.DECRECIENTE || tendencia == Tendencia.SIN_VENTAS) {
            return Math.max(stockMinimo - stockActual, 1);
        }
        return base;
    }

    private RecomendacionReposicion recomendar(InventarioResponse inventario, TendenciaProducto tendencia,
                                               Producto producto, int factor) {
        Tendencia clase = tendencia == null ? null : tendencia.tendencia();
        int puntaje = puntaje(inventario.stockActual(), inventario.stockMinimo(), clase);
        BigDecimal variacion = tendencia == null ? null : tendencia.variacionPorcentaje();
        return new RecomendacionReposicion(
                inventario.id(),
                inventario.productoId(),
                inventario.codigo(),
                inventario.producto(),
                inventario.sucursalId(),
                inventario.sucursal(),
                producto == null ? null : producto.getProveedor().getId(),
                producto == null ? null : producto.getProveedor().getRazonSocial(),
                inventario.stockActual(),
                inventario.stockMinimo(),
                cantidadSugerida(inventario.stockActual(), inventario.stockMinimo(), factor, clase),
                clase,
                variacion,
                puntaje,
                prioridad(puntaje),
                motivo(inventario, clase, variacion));
    }

    private String motivo(InventarioResponse inventario, Tendencia tendencia, BigDecimal variacion) {
        String stock = inventario.agotado()
                ? "Agotado (mínimo %d)".formatted(inventario.stockMinimo())
                : "Stock %d de mínimo %d".formatted(inventario.stockActual(), inventario.stockMinimo());
        String ventas = switch (tendencia == null ? Tendencia.SIN_VENTAS : tendencia) {
            case CRECIENTE -> "ventas en alza (%s %%) según el agente comercial".formatted(variacion);
            case NUEVO -> "producto que empezó a venderse en el último periodo";
            case ESTABLE -> "ventas estables";
            case DECRECIENTE -> "ventas en baja (%s %%): se repone solo hasta el mínimo".formatted(variacion);
            case SIN_VENTAS -> "sin ventas recientes: se repone solo hasta el mínimo";
        };
        return stock + "; " + ventas + ".";
    }

    private Map<Long, Producto> productosConProveedor(Set<Long> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        return productoRepository.findAll((raiz, consulta, cb) -> raiz.get("id").in(ids), Sort.unsorted()).stream()
                .collect(Collectors.toMap(Producto::getId, Function.identity()));
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> productosBajaRotacion(Long sucursalId, Long categoriaId) {
        LocalDate hoy = periodoResolver.hoy();
        KpiResponse kpi = bajaRotacion.calcular(new KpiContexto(hoy, hoy, sucursalId, categoriaId, hoy));
        Object productos = kpi.detalle() == null ? null : kpi.detalle().get("productos");
        return productos instanceof List<?> lista ? (List<Map<String, Object>>) lista : List.of();
    }

    private AnalisisIa interpretar(Priorizacion priorizacion, List<Map<String, Object>> lentos,
                                   List<String> criterios) {
        List<RecomendacionReposicion> recomendaciones = priorizacion.recomendaciones();
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("sucursalId", texto(priorizacion.sucursalId()));
        datos.put("productosBajoMinimo", recomendaciones.size());
        datos.put("productosAgotados", recomendaciones.stream().filter(r -> r.stockActual() <= 0).count());
        datos.put("porPrioridad", recomendaciones.stream()
                .collect(Collectors.groupingBy(RecomendacionReposicion::prioridad, Collectors.counting())));
        datos.put("recomendacionesPrincipales", recomendaciones.stream().limit(MAXIMO_PARA_IA).toList());
        datos.put("criterios", criterios);
        datos.put("productosBajaRotacion", lentos);
        datos.put("informacionDelAgenteComercial", priorizacion.interaccion());
        try {
            String texto = motor.generarTexto(INSTRUCCION,
                    "Datos del análisis de inventario:\n" + mapper.writeValueAsString(datos));
            return AnalisisIa.generado(texto, clienteLlm.modelo());
        } catch (IaNoDisponibleException e) {
            return AnalisisIa.noDisponible(e.getMessage());
        }
    }

    private List<String> criterios() {
        int factor = properties.reposicion().factorStockMinimo();
        int ventana = properties.rotacion().ventanaDias();
        return List.of(
                "Se evalúan los productos cuyo stock actual está por debajo del stock mínimo de su sucursal.",
                "Puntaje (0-100) = agotado (%d) + déficit frente al mínimo (hasta %d) + tendencia de ventas (hasta 30)."
                        .formatted(PESO_AGOTADO, PESO_DEFICIT),
                "Tendencia entregada por el agente comercial: unidades de los últimos %d días frente a los %d anteriores; alza = 30, nuevo = 25, estable = 20, baja = 10, sin ventas = 0."
                        .formatted(ventana, ventana),
                "Prioridad ALTA con %d puntos o más, MEDIA con %d o más y BAJA por debajo."
                        .formatted(UMBRAL_ALTA, UMBRAL_MEDIA),
                "Cantidad sugerida = stock mínimo x %d - stock actual; +20 %% si las ventas van en alza; solo hasta el mínimo si van en baja o no hay ventas."
                        .formatted(factor),
                "Los productos de baja rotación (KPI-4: menos de %d unidades en %d días) se listan como candidatos a promoción, no a compra."
                        .formatted(properties.rotacion().umbralUnidades(), ventana),
                "Las recomendaciones no compran nada: se convierten en órdenes PENDIENTES que una persona debe aprobar.");
    }

    private static long contar(ConsultaTendencias consulta, Tendencia... clases) {
        Set<Tendencia> buscadas = Set.of(clases);
        return consulta.tendencias().stream().filter(t -> buscadas.contains(t.tendencia())).count();
    }

    private static String texto(Long sucursalId) {
        return sucursalId == null ? "todas" : sucursalId.toString();
    }
}
