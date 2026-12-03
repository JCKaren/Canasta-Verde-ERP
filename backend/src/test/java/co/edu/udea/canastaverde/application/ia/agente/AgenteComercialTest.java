package co.edu.udea.canastaverde.application.ia.agente;

import static org.assertj.core.api.Assertions.assertThat;

import co.edu.udea.canastaverde.application.dto.response.TendenciaProducto.Tendencia;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AgenteComercialTest {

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
        assertThat(AgenteComercial.clasificar(unidades, anteriores)).isEqualTo(esperada);
    }
}
