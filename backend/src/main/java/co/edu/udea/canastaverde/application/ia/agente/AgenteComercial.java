package co.edu.udea.canastaverde.application.ia.agente;

import java.util.Objects;
import co.edu.udea.canastaverde.application.dto.request.AnalisisComercialRequest;
import co.edu.udea.canastaverde.application.dto.response.AnalisisComercialResponse;
import co.edu.udea.canastaverde.application.dto.response.AnalisisComercialResponse.Resumen;
import co.edu.udea.canastaverde.application.dto.response.AnalisisComercialResponse.VariacionSucursal;
import co.edu.udea.canastaverde.application.dto.response.AnalisisIa;
import co.edu.udea.canastaverde.application.dto.response.SerieResponse;
import co.edu.udea.canastaverde.application.dto.response.TendenciaProducto;
import co.edu.udea.canastaverde.application.dto.response.TendenciaProducto.Tendencia;
import co.edu.udea.canastaverde.application.ia.ClienteLlm;
import co.edu.udea.canastaverde.application.ia.MotorConversacional;
import co.edu.udea.canastaverde.application.ia.RegistroIa;
import co.edu.udea.canastaverde.application.kpi.Porcentajes;
import co.edu.udea.canastaverde.application.support.Periodo;
import co.edu.udea.canastaverde.application.support.PeriodoResolver;
import co.edu.udea.canastaverde.domain.config.BusinessProperties;
import co.edu.udea.canastaverde.domain.config.IaProperties;
import co.edu.udea.canastaverde.domain.exception.BusinessException;
import co.edu.udea.canastaverde.domain.exception.IaNoDisponibleException;
import co.edu.udea.canastaverde.domain.repository.VentaConfirmadaRepository;
import co.edu.udea.canastaverde.domain.repository.projection.ProductoVendido;
import co.edu.udea.canastaverde.domain.repository.projection.ResumenVentas;
import co.edu.udea.canastaverde.domain.repository.projection.TotalAgrupado;
import co.edu.udea.canastaverde.domain.security.SucursalAccessPolicy;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

/**
 * Agente 2 - Analista comercial (RF-15).
 * <ul>
 *   <li>Analiza las ventas por producto, sucursal, categoría y periodo con consultas a la base de datos.</li>
 *   <li>Identifica tendencias comparando el periodo con el periodo anterior de igual duración.</li>
 *   <li>Pide al modelo de lenguaje que redacte hallazgos y acciones comerciales usando solo esas cifras.</li>
 *   <li>Entrega al agente de inventario la tendencia de cada producto (interacción entre agentes, RF-16).</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class AgenteComercial {

    private static final String TODAS_LAS_SUCURSALES = "todas";

    static final String INSTRUCCION = """
            Eres el Agente Analista Comercial del ERP de La Canasta Verde, una cadena de supermercados de Medellín.
            Recibes en JSON indicadores de ventas calculados por el sistema a partir de la base de datos.
            Reglas:
            - Usa exclusivamente las cifras del JSON; no inventes datos, productos ni porcentajes.
            - Los valores monetarios están en pesos colombianos (COP); escríbelos con separador de miles.
            - Escribe en español, en texto plano con viñetas (-), máximo 220 palabras.
            - Estructura: "Hallazgos" (3 o 4 viñetas con cifras), "Tendencias" (productos en alza y en baja)
              y "Acciones comerciales sugeridas" (3 o 4 acciones concretas: promociones, exhibición, combos,
              refuerzo de surtido en una sucursal).
            - Si un dato es null o una lista está vacía, dilo en lugar de suponerlo.
            - Termina con: "Estas cifras se pueden contrastar en el dashboard con el mismo periodo y sucursal."
            """;

    private final VentaConfirmadaRepository ventaConfirmadaRepository;
    private final SucursalAccessPolicy sucursalAccessPolicy;
    private final PeriodoResolver periodoResolver;
    private final MotorConversacional motor;
    private final ClienteLlm clienteLlm;
    private final RegistroIa registro;
    private final BusinessProperties properties;
    private final IaProperties iaProperties;
    private final ObjectMapper mapper;
    private final Clock clock;

    public AnalisisComercialResponse analizar(AnalisisComercialRequest request) {
        AnalisisComercialRequest parametros = Optional.ofNullable(request).orElseGet(AnalisisComercialRequest::vacio);
        try {
            Periodo periodo = periodoResolver.ventas(parametros.fechaInicio(), parametros.fechaFin());
            Periodo anterior = anterior(periodo);
            Long sucursalId = sucursalAccessPolicy.resolverFiltro(parametros.sucursalId());

            Resumen resumen = resumen(periodo, anterior, sucursalId);
            List<VariacionSucursal> sucursales = variacionPorSucursal(periodo, anterior, sucursalId);
            List<SerieResponse> categorias = ventaConfirmadaRepository
                    .totalPorCategoria(periodo.inicio(), periodo.finExclusivo(), sucursalId, null).stream()
                    .map(total -> new SerieResponse(total.nombre(), total.total()))
                    .toList();
            List<TendenciaProducto> tendencias = tendencias(periodo, anterior, sucursalId);
            List<TendenciaProducto> enAlza = tendencias.stream()
                    .filter(t -> t.tendencia() == Tendencia.CRECIENTE || t.tendencia() == Tendencia.NUEVO)
                    .sorted(Comparator.comparingLong(AgenteComercial::diferencia).reversed())
                    .limit(iaProperties.agentes().comercial().maximoListado())
                    .toList();
            List<TendenciaProducto> enBaja = tendencias.stream()
                    .filter(t -> t.tendencia() == Tendencia.DECRECIENTE || t.tendencia() == Tendencia.SIN_VENTAS)
                    .sorted(Comparator.comparingLong(AgenteComercial::diferencia))
                    .limit(iaProperties.agentes().comercial().maximoListado())
                    .toList();
            List<String> criterios = criterios();

            Map<String, Object> datos = new LinkedHashMap<>();
            datos.put("periodo", periodo.desde() + " a " + periodo.hasta());
            datos.put("periodoAnterior", anterior.desde() + " a " + anterior.hasta());
            datos.put("sucursalId", alcance(sucursalId));
            datos.put("resumen", resumen);
            datos.put("ventasPorSucursal", sucursales);
            datos.put("ventasPorCategoria", categorias);
            datos.put("productosEnAlza", enAlza);
            datos.put("productosEnBaja", enBaja);
            datos.put("criterios", criterios);
            AnalisisIa analisis = interpretar(datos);

            IaProperties.Agentes.Comercial config = iaProperties.agentes().comercial();
            registro.exito(config.accionAnalisis(), config.nombre(), "periodo=%s..%s sucursal=%s enAlza=%d enBaja=%d ia=%s"
                    .formatted(periodo.desde(), periodo.hasta(), alcance(sucursalId),
                            enAlza.size(), enBaja.size(), analisis.iaDisponible() ? "si" : "no"));
            return new AnalisisComercialResponse(config.nombre(), periodo.desde(), periodo.hasta(), anterior.desde(),
                    anterior.hasta(), sucursalId, resumen, sucursales, categorias, enAlza, enBaja, criterios,
                    analisis, LocalDateTime.now(clock));
        } catch (BusinessException e) {
            IaProperties.Agentes.Comercial config = iaProperties.agentes().comercial();
            registro.fallo(config.accionAnalisis(), config.nombre(), e.getMessage());
            throw e;
        }
    }

    /**
     * Servicio que este agente ofrece al agente de inventario (RF-16): tendencia de cada producto en la ventana
     * de rotación configurada (por defecto, últimos 30 días frente a los 30 anteriores).
     */
    public ConsultaTendencias tendenciasRecientes(Long sucursalId) {
        LocalDate hoy = periodoResolver.hoy();
        Periodo periodo = new Periodo(hoy.minusDays(properties.rotacion().ventanaDias() - 1L), hoy);
        List<TendenciaProducto> tendencias = tendencias(periodo, anterior(periodo), sucursalId);
        IaProperties.Agentes.Comercial config = iaProperties.agentes().comercial();
        registro.exito(config.accionConsultaEntreAgentes(), config.nombre(),
                "Tendencias entregadas al agente de inventario: periodo=%s..%s sucursal=%s productos=%d"
                        .formatted(periodo.desde(), periodo.hasta(), alcance(sucursalId),
                                tendencias.size()));
        return new ConsultaTendencias(periodo.desde(), periodo.hasta(), tendencias);
    }

    /** Tendencias por producto para un periodo libre; la usa el chatbot como herramienta. */
    public ConsultaTendencias tendencias(LocalDate fechaInicio, LocalDate fechaFin, Long sucursalSolicitada) {
        Periodo periodo = periodoResolver.ventas(fechaInicio, fechaFin);
        Long sucursalId = sucursalAccessPolicy.resolverFiltro(sucursalSolicitada);
        return new ConsultaTendencias(periodo.desde(), periodo.hasta(),
                tendencias(periodo, anterior(periodo), sucursalId));
    }

    public record ConsultaTendencias(LocalDate fechaInicio, LocalDate fechaFin, List<TendenciaProducto> tendencias) {

        public Map<Long, TendenciaProducto> porProducto() {
            return tendencias.stream().collect(Collectors.toMap(TendenciaProducto::productoId, Function.identity()));
        }
    }

    Tendencia clasificar(long unidades, long unidadesAnterior) {
        if (unidadesAnterior == 0) {
            return unidades > 0 ? Tendencia.NUEVO : Tendencia.ESTABLE;
        }
        if (unidades == 0) {
            return Tendencia.SIN_VENTAS;
        }
        BigDecimal umbral = iaProperties.agentes().comercial().umbralTendencia();
        BigDecimal variacion = Porcentajes.variacion(BigDecimal.valueOf(unidades), BigDecimal.valueOf(unidadesAnterior));
        if (variacion.compareTo(umbral) >= 0) {
            return Tendencia.CRECIENTE;
        }
        if (variacion.compareTo(umbral.negate()) <= 0) {
            return Tendencia.DECRECIENTE;
        }
        return Tendencia.ESTABLE;
    }

    private List<TendenciaProducto> tendencias(Periodo periodo, Periodo anterior, Long sucursalId) {
        Map<Long, ProductoVendido> actuales = vendidos(periodo, sucursalId);
        Map<Long, ProductoVendido> previos = vendidos(anterior, sucursalId);
        Set<Long> productos = new LinkedHashSet<>(actuales.keySet());
        productos.addAll(previos.keySet());
        return productos.stream()
                .map(id -> tendencia(actuales.get(id), previos.get(id)))
                .toList();
    }

    private TendenciaProducto tendencia(ProductoVendido actual, ProductoVendido previo) {
        ProductoVendido referencia = Objects.requireNonNullElse(actual, previo);
        long unidades = actual == null ? 0 : actual.unidades();
        long unidadesAnterior = previo == null ? 0 : previo.unidades();
        return new TendenciaProducto(referencia.id(), referencia.codigo(), referencia.nombre(), unidades,
                unidadesAnterior, actual == null ? BigDecimal.ZERO : actual.total(),
                Porcentajes.variacion(BigDecimal.valueOf(unidades), BigDecimal.valueOf(unidadesAnterior)),
                clasificar(unidades, unidadesAnterior));
    }

    private Map<Long, ProductoVendido> vendidos(Periodo periodo, Long sucursalId) {
        return ventaConfirmadaRepository.productosMasVendidos(periodo.inicio(), periodo.finExclusivo(), sucursalId,
                        null, Pageable.unpaged()).stream()
                .collect(Collectors.toMap(ProductoVendido::id, Function.identity(), (a, b) -> a, LinkedHashMap::new));
    }

    private Resumen resumen(Periodo periodo, Periodo anterior, Long sucursalId) {
        ResumenVentas actual = ventaConfirmadaRepository.resumir(periodo.inicio(), periodo.finExclusivo(), sucursalId, null);
        ResumenVentas previo = ventaConfirmadaRepository.resumir(anterior.inicio(), anterior.finExclusivo(), sucursalId, null);
        BigDecimal ticket = actual.numeroVentas() == 0 ? null
                : actual.ventas().divide(BigDecimal.valueOf(actual.numeroVentas()), 2, RoundingMode.HALF_UP);
        return new Resumen(actual.ventas(), previo.ventas(), Porcentajes.variacion(actual.ventas(), previo.ventas()),
                actual.numeroVentas(), ticket,
                Porcentajes.calcular(actual.ventas().subtract(actual.costo()), actual.ventas()));
    }

    private List<VariacionSucursal> variacionPorSucursal(Periodo periodo, Periodo anterior, Long sucursalId) {
        Map<Long, BigDecimal> previas = ventaConfirmadaRepository
                .totalPorSucursal(anterior.inicio(), anterior.finExclusivo(), sucursalId, null).stream()
                .collect(Collectors.toMap(TotalAgrupado::id, TotalAgrupado::total));
        return ventaConfirmadaRepository.totalPorSucursal(periodo.inicio(), periodo.finExclusivo(), sucursalId, null)
                .stream()
                .map(total -> {
                    BigDecimal previa = previas.getOrDefault(total.id(), BigDecimal.ZERO);
                    return new VariacionSucursal(total.id(), total.nombre(), total.total(), previa,
                            Porcentajes.variacion(total.total(), previa));
                })
                .toList();
    }

    private AnalisisIa interpretar(Map<String, Object> datos) {
        try {
            String texto = motor.generarTexto(INSTRUCCION,
                    "Datos del análisis comercial:\n" + mapper.writeValueAsString(datos));
            return AnalisisIa.generado(texto, clienteLlm.modelo());
        } catch (IaNoDisponibleException e) {
            return AnalisisIa.noDisponible(e.getMessage());
        }
    }

    private List<String> criterios() {
        BigDecimal umbral = iaProperties.agentes().comercial().umbralTendencia();
        return List.of(
                "Las cifras salen de las ventas CONFIRMADAS (vista v_venta_confirmada), la misma fuente del dashboard.",
                "Cada producto se compara con el periodo anterior de igual duración.",
                "Tendencia en alza: unidades +%s %% o más; en baja: -%s %% o menos; NUEVO si no vendió antes."
                        .formatted(umbral, umbral),
                "Margen bruto = (ventas - costo de lo vendido) / ventas x 100; ticket promedio = ventas / número de ventas.");
    }

    private static Periodo anterior(Periodo periodo) {
        LocalDate hasta = periodo.desde().minusDays(1);
        return new Periodo(hasta.minusDays(periodo.dias() - 1), hasta);
    }

    private static long diferencia(TendenciaProducto tendencia) {
        return tendencia.unidades() - tendencia.unidadesAnterior();
    }

    private static Object alcance(Long sucursalId) {
        return sucursalId == null ? TODAS_LAS_SUCURSALES : sucursalId;
    }
}
