package co.edu.udea.canastaverde.application.kpi;

import co.edu.udea.canastaverde.application.dto.response.KpiResponse;
import java.math.BigDecimal;

public abstract class AbstractKpiCalculator implements KpiCalculator {

    @Override
    public final KpiResponse calcular(KpiContexto contexto) {
        KpiDefinicion definicion = definicion();
        Medicion medicion = medir(contexto);
        Boolean cumple = medicion.evaluable() ? comparacion().cumple(medicion.indicador(), meta()) : null;
        return new KpiResponse(
                definicion.codigo(), definicion.nombre(), definicion.definicion(), definicion.formula(),
                definicion.periodo(), definicion.fuente(), definicion.unidad(), medicion.valor(),
                descripcionMeta(), cumple, interpretar(definicion, medicion, cumple), medicion.detalle());
    }

    protected abstract KpiDefinicion definicion();

    protected abstract BigDecimal meta();

    protected abstract Comparacion comparacion();

    protected abstract Medicion medir(KpiContexto contexto);

    protected abstract String accionSugerida();

    protected String descripcionMeta() {
        return comparacion().simbolo() + " " + meta().stripTrailingZeros().toPlainString() + " %";
    }

    private String interpretar(KpiDefinicion definicion, Medicion medicion, Boolean cumple) {
        if (!medicion.tieneDatos()) {
            return definicion.nombre() + ": no hay datos suficientes en el periodo para calcular el indicador.";
        }
        if (cumple == null) {
            return definicion.nombre() + ": no hay un periodo de referencia para evaluar la meta (" + descripcionMeta() + ").";
        }
        if (cumple) {
            return definicion.nombre() + ": cumple la meta (" + descripcionMeta() + ").";
        }
        return definicion.nombre() + ": no cumple la meta (" + descripcionMeta() + "). " + accionSugerida();
    }
}
