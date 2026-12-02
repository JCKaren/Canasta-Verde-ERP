package co.edu.udea.canastaverde.application.kpi;

import java.math.BigDecimal;
import java.util.Map;

public record Medicion(BigDecimal valor, BigDecimal indicador, Map<String, Object> detalle) {

    public static Medicion de(BigDecimal valor, Map<String, Object> detalle) {
        return new Medicion(valor, valor, detalle);
    }

    public boolean tieneDatos() {
        return valor != null;
    }

    public boolean evaluable() {
        return indicador != null;
    }
}
