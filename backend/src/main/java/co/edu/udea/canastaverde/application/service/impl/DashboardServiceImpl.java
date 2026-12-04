package co.edu.udea.canastaverde.application.service.impl;

import co.edu.udea.canastaverde.application.dto.request.DashboardFiltro;
import co.edu.udea.canastaverde.application.dto.response.DashboardResponse;
import co.edu.udea.canastaverde.application.dto.response.GraficosResponse;
import co.edu.udea.canastaverde.application.dto.response.KpiResponse;
import co.edu.udea.canastaverde.application.dto.response.ProductoTopResponse;
import co.edu.udea.canastaverde.application.dto.response.SerieResponse;
import co.edu.udea.canastaverde.application.kpi.Granularidad;
import co.edu.udea.canastaverde.application.kpi.KpiCalculator;
import co.edu.udea.canastaverde.application.kpi.KpiContexto;
import co.edu.udea.canastaverde.application.service.DashboardService;
import co.edu.udea.canastaverde.application.support.Periodo;
import co.edu.udea.canastaverde.application.support.PeriodoResolver;
import co.edu.udea.canastaverde.domain.config.BusinessProperties;
import co.edu.udea.canastaverde.domain.exception.ResourceNotFoundException;
import co.edu.udea.canastaverde.domain.repository.CategoriaRepository;
import co.edu.udea.canastaverde.domain.repository.SucursalRepository;
import co.edu.udea.canastaverde.domain.repository.VentaConfirmadaRepository;
import co.edu.udea.canastaverde.domain.repository.projection.TotalAgrupado;
import co.edu.udea.canastaverde.domain.repository.projection.VentaDiaria;
import co.edu.udea.canastaverde.domain.security.SucursalAccessPolicy;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.LongPredicate;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class DashboardServiceImpl implements DashboardService {

    private final List<KpiCalculator> calculadores;
    private final VentaConfirmadaRepository ventaConfirmadaRepository;
    private final SucursalRepository sucursalRepository;
    private final CategoriaRepository categoriaRepository;
    private final SucursalAccessPolicy sucursalAccessPolicy;
    private final PeriodoResolver periodoResolver;
    private final BusinessProperties properties;
    private final Clock clock;

    public DashboardServiceImpl(List<KpiCalculator> calculadores,
                                VentaConfirmadaRepository ventaConfirmadaRepository,
                                SucursalRepository sucursalRepository,
                                CategoriaRepository categoriaRepository,
                                SucursalAccessPolicy sucursalAccessPolicy,
                                PeriodoResolver periodoResolver,
                                BusinessProperties properties,
                                Clock clock) {
        this.calculadores = calculadores.stream().sorted(Comparator.comparingInt(KpiCalculator::orden)).toList();
        this.ventaConfirmadaRepository = ventaConfirmadaRepository;
        this.sucursalRepository = sucursalRepository;
        this.categoriaRepository = categoriaRepository;
        this.sucursalAccessPolicy = sucursalAccessPolicy;
        this.periodoResolver = periodoResolver;
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    public DashboardResponse generar(DashboardFiltro filtro) {
        KpiContexto contexto = construirContexto(filtro);
        List<KpiResponse> kpis = calcular(contexto);
        Granularidad granularidad = Optional.ofNullable(filtro.granularidad()).orElseGet(() -> Granularidad.sugerida(contexto.dias(), properties.dashboard()));
        GraficosResponse graficos = graficos(contexto, granularidad);
        return new DashboardResponse(
                new DashboardResponse.FiltroAplicado(contexto.desde(), contexto.hasta(), contexto.sucursalId(),
                contexto.categoriaId()), LocalDateTime.now(clock), kpis, graficos, interpretar(kpis, graficos));
    }

    @Override
    public List<KpiResponse> calcularKpis(DashboardFiltro filtro) {
        return calcular(construirContexto(filtro));
    }

    private List<KpiResponse> calcular(KpiContexto contexto) {
        return calculadores.stream().map(calculador -> calculador.calcular(contexto)).toList();
    }

    private KpiContexto construirContexto(DashboardFiltro filtro) {
        Periodo periodo = periodoResolver.mesEnCurso(filtro.fechaInicio(), filtro.fechaFin());
        Long sucursalId = sucursalAccessPolicy.resolverFiltro(filtro.sucursalId());
        validarExistencia(sucursalId, sucursalRepository::existsById, "Sucursal");
        validarExistencia(filtro.categoriaId(), categoriaRepository::existsById, "Categoría");
        return new KpiContexto(periodo.desde(), periodo.hasta(), sucursalId, filtro.categoriaId(), periodoResolver.hoy());
    }

    private void validarExistencia(Long id, LongPredicate existe, String recurso) {
        if (id != null && !existe.test(id)) {
            throw new ResourceNotFoundException(recurso, id);
        }
    }

    private GraficosResponse graficos(KpiContexto contexto, Granularidad granularidad) {
        return new GraficosResponse(
                series(ventaConfirmadaRepository.totalPorSucursal(contexto.inicio(), contexto.finExclusivo(),
                    contexto.sucursalId(), contexto.categoriaId())),
                    granularidad,
                    agruparPorPeriodo(ventaConfirmadaRepository.totalPorDia(contexto.inicio(),
                    contexto.finExclusivo(), contexto.sucursalId(), contexto.categoriaId()), granularidad),
                    series(ventaConfirmadaRepository.totalPorCategoria(contexto.inicio(), contexto.finExclusivo(),
                    contexto.sucursalId(), contexto.categoriaId())),
                    ventaConfirmadaRepository.productosMasVendidos(contexto.inicio(), contexto.finExclusivo(),
                    contexto.sucursalId(), contexto.categoriaId(), PageRequest.of(0, properties.dashboard().topProductos()))
                    .stream()
                    .map(ProductoTopResponse::from)
                    .toList());
    }

    private List<SerieResponse> series(List<TotalAgrupado> totales) {
        return totales.stream().map(total -> new SerieResponse(total.nombre(), total.total())).toList();
    }

    private List<SerieResponse> agruparPorPeriodo(List<VentaDiaria> diarias, Granularidad granularidad) {
        Map<LocalDate, BigDecimal> agrupado = diarias.stream()
                .collect(Collectors.toMap(
                        diaria -> granularidad.agrupar(diaria.fecha()),
                        VentaDiaria::total,
                        BigDecimal::add,
                        TreeMap::new));
        return agrupado.entrySet().stream()
                .map(entrada -> new SerieResponse(entrada.getKey().toString(), entrada.getValue()))
                .toList();
    }

    private List<String> interpretar(List<KpiResponse> kpis, GraficosResponse graficos) {
        List<String> interpretacion = new ArrayList<>(kpis.stream().map(KpiResponse::interpretacion).toList());
        long incumplidos = kpis.stream().filter(kpi -> Boolean.FALSE.equals(kpi.cumpleMeta())).count();
        interpretacion.add(0, "Se cumplen %d de %d indicadores con meta evaluable.".formatted(
                kpis.stream().filter(kpi -> Boolean.TRUE.equals(kpi.cumpleMeta())).count(),
                kpis.stream().filter(kpi -> kpi.cumpleMeta() != null).count()));
        List<SerieResponse> sucursales = graficos.ventasPorSucursal();
        if (sucursales.size() > 1) {
            interpretacion.add("La sucursal con mayor venta es %s y la de menor venta es %s.".formatted(
                    sucursales.getFirst().etiqueta(), sucursales.getLast().etiqueta()));
        }
        graficos.ventasPorCategoria().stream().findFirst().ifPresent(categoria ->
                interpretacion.add("La categoría con mayor participación en ventas es " + categoria.etiqueta() + "."));
        graficos.productosMasVendidos().stream().findFirst().ifPresent(producto ->
                interpretacion.add("El producto más vendido en valor es " + producto.producto() + "."));
        if (incumplidos > 0) {
            interpretacion.add("Priorice las acciones sugeridas en los " + incumplidos + " indicadores fuera de meta.");
        }
        return interpretacion;
    }
}
