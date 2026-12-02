package co.edu.udea.canastaverde.application.kpi.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import co.edu.udea.canastaverde.application.dto.response.KpiResponse;
import co.edu.udea.canastaverde.application.kpi.KpiContexto;
import co.edu.udea.canastaverde.domain.config.BusinessProperties;
import co.edu.udea.canastaverde.domain.repository.InventarioRepository;
import co.edu.udea.canastaverde.domain.repository.VentaConfirmadaRepository;
import co.edu.udea.canastaverde.domain.repository.projection.ComprasCliente;
import co.edu.udea.canastaverde.domain.repository.projection.ResumenVentas;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.jpa.domain.Specification;

@ExtendWith(MockitoExtension.class)
class KpiCalculatorsTest {

    private static final KpiContexto CONTEXTO = new KpiContexto(
            LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30), null, null, LocalDate.of(2026, 12, 1));

    private static final BusinessProperties PROPIEDADES = new BusinessProperties(
            "America/Bogota",
            new BusinessProperties.Rotacion(5, 30, 15),
            new BusinessProperties.Metas(new BigDecimal("5"), new BigDecimal("20"), new BigDecimal("3"),
                    new BigDecimal("10"), new BigDecimal("90"), new BigDecimal("30")),
            new BusinessProperties.Consultas(366, 30, 7),
            new BusinessProperties.Reposicion(2),
            new BusinessProperties.Dashboard(10, 31, 120),
            new BusinessProperties.Auditoria(900));

    @Mock
    private VentaConfirmadaRepository ventaConfirmadaRepository;
    @Mock
    private InventarioRepository inventarioRepository;

    @Test
    void margenBrutoSeCalculaSobreVentasYCosto() {
        when(ventaConfirmadaRepository.resumir(any(), any(), any(), any()))
                .thenReturn(new ResumenVentas(new BigDecimal("1000000"), new BigDecimal("750000"), 40L));

        KpiResponse kpi = new MargenBrutoKpiCalculator(ventaConfirmadaRepository, PROPIEDADES).calcular(CONTEXTO);

        assertThat(kpi.valor()).isEqualByComparingTo("25.00");
        assertThat(kpi.cumpleMeta()).isTrue();
    }

    @Test
    void margenBrutoSinVentasIndicaQueNoHayDatos() {
        when(ventaConfirmadaRepository.resumir(any(), any(), any(), any()))
                .thenReturn(new ResumenVentas(BigDecimal.ZERO, BigDecimal.ZERO, 0L));

        KpiResponse kpi = new MargenBrutoKpiCalculator(ventaConfirmadaRepository, PROPIEDADES).calcular(CONTEXTO);

        assertThat(kpi.valor()).isNull();
        assertThat(kpi.cumpleMeta()).isNull();
        assertThat(kpi.interpretacion()).contains("no hay datos suficientes");
    }

    @Test
    void nivelDeAgotamientoSobreLaMetaNoCumple() {
        when(inventarioRepository.count(any(Specification.class))).thenReturn(120L, 6L);

        KpiResponse kpi = new NivelAgotamientoKpiCalculator(inventarioRepository, PROPIEDADES).calcular(CONTEXTO);

        assertThat(kpi.valor()).isEqualByComparingTo("5.00");
        assertThat(kpi.cumpleMeta()).isFalse();
        assertThat(kpi.interpretacion()).contains("no cumple");
    }

    @Test
    void clientesRecurrentesCuentaClientesConMasDeUnaCompra() {
        when(ventaConfirmadaRepository.comprasPorCliente(any(), any(), any(), any()))
                .thenReturn(List.of(new ComprasCliente(1L, 3L), new ComprasCliente(2L, 1L),
                        new ComprasCliente(3L, 2L), new ComprasCliente(4L, 1L)));

        KpiResponse kpi = new ClientesRecurrentesKpiCalculator(ventaConfirmadaRepository, PROPIEDADES).calcular(CONTEXTO);

        assertThat(kpi.valor()).isEqualByComparingTo("2");
        assertThat(kpi.detalle()).containsEntry("porcentajeRecurrentes", new BigDecimal("50.00"));
        assertThat(kpi.cumpleMeta()).isTrue();
    }
}
