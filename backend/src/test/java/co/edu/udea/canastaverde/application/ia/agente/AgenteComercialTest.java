package co.edu.udea.canastaverde.application.ia.agente;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import co.edu.udea.canastaverde.application.dto.response.TendenciaProducto.Tendencia;
import co.edu.udea.canastaverde.application.ia.ClienteLlm;
import co.edu.udea.canastaverde.application.ia.MotorConversacional;
import co.edu.udea.canastaverde.application.ia.RegistroIa;
import co.edu.udea.canastaverde.application.support.PeriodoResolver;
import co.edu.udea.canastaverde.domain.config.IaProperties;
import co.edu.udea.canastaverde.domain.repository.VentaConfirmadaRepository;
import co.edu.udea.canastaverde.domain.security.SucursalAccessPolicy;
import java.math.BigDecimal;
import java.time.Clock;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import tools.jackson.databind.json.JsonMapper;

class AgenteComercialTest {

    private final AgenteComercial agente = new AgenteComercial(
            mock(VentaConfirmadaRepository.class), mock(SucursalAccessPolicy.class), mock(PeriodoResolver.class),
            mock(MotorConversacional.class), mock(ClienteLlm.class), mock(RegistroIa.class), null,
            new IaProperties(null, 6, null, null, new IaProperties.Agentes(null,
                    new IaProperties.Agentes.Comercial("Agente analista comercial", "ANALISIS_COMERCIAL",
                            "CONSULTA_ENTRE_AGENTES", BigDecimal.valueOf(15), 8))),
            JsonMapper.builder().build(), Clock.systemUTC());

    @ParameterizedTest(name = "{0} unidades frente a {1} anteriores = {2}")
    @CsvSource({
            "115, 100, CRECIENTE",
            "114, 100, ESTABLE",
            "86, 100, ESTABLE",
            "85, 100, DECRECIENTE",
            "10, 0, NUEVO",
            "0, 12, SIN_VENTAS"
    })
    void clasificaLaTendenciaConUnUmbralDe15PorCiento(long unidades, long anteriores, Tendencia esperada) {
        assertThat(agente.clasificar(unidades, anteriores)).isEqualTo(esperada);
    }
}
