package co.edu.udea.canastaverde.application.ia.agente;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import co.edu.udea.canastaverde.application.dto.request.AnalisisInventarioRequest;
import co.edu.udea.canastaverde.application.dto.response.AnalisisInventarioResponse;
import co.edu.udea.canastaverde.application.dto.response.InventarioResponse;
import co.edu.udea.canastaverde.application.dto.response.KpiResponse;
import co.edu.udea.canastaverde.application.dto.response.RecomendacionReposicion;
import co.edu.udea.canastaverde.application.dto.response.RecomendacionReposicion.Prioridad;
import co.edu.udea.canastaverde.application.dto.response.TendenciaProducto;
import co.edu.udea.canastaverde.application.dto.response.TendenciaProducto.Tendencia;
import co.edu.udea.canastaverde.application.ia.ClienteLlm;
import co.edu.udea.canastaverde.application.ia.MotorConversacional;
import co.edu.udea.canastaverde.application.ia.RegistroIa;
import co.edu.udea.canastaverde.application.ia.agente.AgenteComercial.ConsultaTendencias;
import co.edu.udea.canastaverde.application.kpi.impl.BajaRotacionKpiCalculator;
import co.edu.udea.canastaverde.application.service.InventarioService;
import co.edu.udea.canastaverde.application.service.OrdenCompraService;
import co.edu.udea.canastaverde.application.support.PeriodoResolver;
import co.edu.udea.canastaverde.domain.config.BusinessProperties;
import co.edu.udea.canastaverde.domain.config.IaProperties;
import co.edu.udea.canastaverde.domain.entity.Producto;
import co.edu.udea.canastaverde.domain.entity.Proveedor;
import co.edu.udea.canastaverde.domain.exception.IaNoDisponibleException;
import co.edu.udea.canastaverde.domain.repository.ProductoRepository;
import co.edu.udea.canastaverde.domain.security.SucursalAccessPolicy;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import tools.jackson.databind.json.JsonMapper;

@ExtendWith(MockitoExtension.class)
class AgenteInventarioTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 2);
    private static final BusinessProperties PROPIEDADES = new BusinessProperties(
            "America/Bogota",
            new BusinessProperties.Rotacion(5, 30, 15),
            new BusinessProperties.Metas(new BigDecimal("5"), new BigDecimal("20"), new BigDecimal("3"),
                    new BigDecimal("10"), new BigDecimal("90"), new BigDecimal("30")),
            new BusinessProperties.Consultas(366, 30, 7),
            new BusinessProperties.Reposicion(2),
            new BusinessProperties.Dashboard(10, 31, 120),
            new BusinessProperties.Auditoria(900));
    private static final IaProperties IA_PROPIEDADES = new IaProperties(null, 6, null, null,
            new IaProperties.Agentes(
                    new IaProperties.Agentes.Inventario("Agente analista de inventario", "ANALISIS_INVENTARIO",
                            "GENERAR_BORRADORES_OC", 35, 35, 75, 35, 1.2, 15, 100, 30, 25, 20, 10, 0),
                    new IaProperties.Agentes.Comercial("Agente analista comercial", "ANALISIS_COMERCIAL",
                            "CONSULTA_ENTRE_AGENTES", BigDecimal.valueOf(15), 8)));

    @Mock
    private InventarioService inventarioService;
    @Mock
    private ProductoRepository productoRepository;
    @Mock
    private OrdenCompraService ordenCompraService;
    @Mock
    private BajaRotacionKpiCalculator bajaRotacion;
    @Mock
    private AgenteComercial agenteComercial;
    @Mock
    private SucursalAccessPolicy sucursalAccessPolicy;
    @Mock
    private PeriodoResolver periodoResolver;
    @Mock
    private MotorConversacional motor;
    @Mock
    private ClienteLlm clienteLlm;
    @Mock
    private RegistroIa registro;

    private AgenteInventario agente;

    @BeforeEach
    void configurar() {
        agente = new AgenteInventario(inventarioService, productoRepository, ordenCompraService, bajaRotacion,
                agenteComercial, sucursalAccessPolicy, periodoResolver, motor, clienteLlm, registro, PROPIEDADES,
                IA_PROPIEDADES, JsonMapper.builder().build(),
                Clock.fixed(Instant.parse("2026-12-02T15:00:00Z"), ZoneId.of("America/Bogota")));
    }

    @Test
    void elPuntajeCombinaAgotamientoDeficitYTendencia() {
        assertThat(agente.puntaje(0, 10, Tendencia.CRECIENTE)).isEqualTo(100);
        assertThat(agente.puntaje(0, 10, Tendencia.ESTABLE)).isEqualTo(90);
        assertThat(agente.puntaje(5, 10, Tendencia.CRECIENTE)).isEqualTo(48);
        assertThat(agente.puntaje(8, 10, Tendencia.DECRECIENTE)).isEqualTo(17);
        assertThat(agente.puntaje(0, 10, null)).isEqualTo(70);
    }

    @Test
    void asignaLaPrioridadSegunLosUmbrales() {
        assertThat(agente.prioridad(75)).isEqualTo(Prioridad.ALTA);
        assertThat(agente.prioridad(74)).isEqualTo(Prioridad.MEDIA);
        assertThat(agente.prioridad(35)).isEqualTo(Prioridad.MEDIA);
        assertThat(agente.prioridad(34)).isEqualTo(Prioridad.BAJA);
    }

    @Test
    void ajustaLaCantidadSugeridaSegunLaTendencia() {
        // Regla base del ERP: stock mínimo x factor - stock actual = 10 x 2 - 4 = 16
        assertThat(agente.cantidadSugerida(4, 10, 2, Tendencia.ESTABLE)).isEqualTo(16);
        assertThat(agente.cantidadSugerida(4, 10, 2, Tendencia.CRECIENTE)).isEqualTo(20);
        assertThat(agente.cantidadSugerida(4, 10, 2, Tendencia.DECRECIENTE)).isEqualTo(6);
        assertThat(agente.cantidadSugerida(4, 10, 2, null)).isEqualTo(6);
    }

    @Test
    void consultaAlAgenteComercialYPriorizaLosProductosConVentasEnAlza() {
        when(sucursalAccessPolicy.resolverFiltro(1L)).thenReturn(1L);
        when(inventarioService.buscar(1L, null, true, null)).thenReturn(List.of(
                inventario(100L, 10L, "Arroz 1 kg", 5, 10),
                inventario(101L, 11L, "Café 500 g", 5, 10)));
        when(agenteComercial.tendenciasRecientes(1L)).thenReturn(new ConsultaTendencias(
                HOY.minusDays(29), HOY, List.of(
                        tendencia(10L, "Arroz 1 kg", 50, 80, Tendencia.DECRECIENTE),
                        tendencia(11L, "Café 500 g", 90, 60, Tendencia.CRECIENTE))));
        when(productoRepository.findAll(any(Specification.class), any(Sort.class))).thenReturn(List.of(
                producto(10L, "Arroz 1 kg"), producto(11L, "Café 500 g")));

        AgenteInventario.Priorizacion priorizacion = agente.priorizar(1L, null);

        verify(agenteComercial).tendenciasRecientes(1L);
        List<RecomendacionReposicion> recomendaciones = priorizacion.recomendaciones();
        assertThat(recomendaciones).extracting(RecomendacionReposicion::producto)
                .containsExactly("Café 500 g", "Arroz 1 kg");
        assertThat(recomendaciones.getFirst().cantidadSugerida()).isEqualTo(18);
        assertThat(recomendaciones.getFirst().motivo()).contains("alza");
        assertThat(recomendaciones.getFirst().proveedor()).isEqualTo("Distribuidora Andina");
        assertThat(priorizacion.interaccion().agenteConsultado())
                .isEqualTo(IA_PROPIEDADES.agentes().comercial().nombre());
        assertThat(priorizacion.interaccion().productosEnAlza()).isEqualTo(1);
        assertThat(priorizacion.interaccion().productosEnBaja()).isEqualTo(1);
    }

    @Test
    void siLaIaNoEstaDisponibleEntregaLosResultadosCalculadosYLoAdvierte() {
        when(sucursalAccessPolicy.resolverFiltro(null)).thenReturn(null);
        when(inventarioService.buscar(null, null, true, null)).thenReturn(List.of());
        when(agenteComercial.tendenciasRecientes(null)).thenReturn(new ConsultaTendencias(HOY.minusDays(29), HOY, List.of()));
        when(periodoResolver.hoy()).thenReturn(HOY);
        when(bajaRotacion.calcular(any())).thenReturn(new KpiResponse("KPI-4", "Baja rotación", "", "", "", "",
                "productos", BigDecimal.ONE, "", true, "",
                Map.of("productos", List.of(Map.of("nombre", "Salsa de soya")))));
        when(motor.generarTexto(anyString(), anyString())).thenThrow(new IaNoDisponibleException());

        AnalisisInventarioResponse respuesta = agente.analizar(AnalisisInventarioRequest.vacio());

        assertThat(respuesta.analisis().iaDisponible()).isFalse();
        assertThat(respuesta.analisis().texto()).startsWith(IaNoDisponibleException.MENSAJE);
        assertThat(respuesta.productosBajaRotacion()).hasSize(1);
        assertThat(respuesta.criterios()).isNotEmpty();
        verify(registro).exito(eq(IA_PROPIEDADES.agentes().inventario().accionAnalisis()),
                eq(IA_PROPIEDADES.agentes().inventario().nombre()), anyString());
    }

    private static InventarioResponse inventario(Long id, Long productoId, String nombre, int stock, int minimo) {
        return new InventarioResponse(id, productoId, "P-" + productoId, nombre, "Despensa", 1L, "Laureles", stock,
                minimo, stock < minimo, stock == 0, null);
    }

    private static TendenciaProducto tendencia(Long productoId, String nombre, long unidades, long anteriores,
                                               Tendencia clase) {
        return new TendenciaProducto(productoId, "P-" + productoId, nombre, unidades, anteriores, BigDecimal.TEN,
                BigDecimal.valueOf((unidades - anteriores) * 100 / anteriores), clase);
    }

    private static Producto producto(Long id, String nombre) {
        return Producto.builder()
                .id(id)
                .nombre(nombre)
                .proveedor(Proveedor.builder().id(7L).razonSocial("Distribuidora Andina").build())
                .build();
    }
}
