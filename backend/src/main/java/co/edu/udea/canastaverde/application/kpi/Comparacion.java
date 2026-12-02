package co.edu.udea.canastaverde.application.kpi;

import java.math.BigDecimal;

public enum Comparacion {
    MAYOR_O_IGUAL("≥") {
        @Override
        public boolean cumple(BigDecimal indicador, BigDecimal meta) {
            return indicador.compareTo(meta) >= 0;
        }
    },
    MENOR_O_IGUAL("≤") {
        @Override
        public boolean cumple(BigDecimal indicador, BigDecimal meta) {
            return indicador.compareTo(meta) <= 0;
        }
    };

    private final String simbolo;

    Comparacion(String simbolo) {
        this.simbolo = simbolo;
    }

    public String simbolo() {
        return simbolo;
    }

    public abstract boolean cumple(BigDecimal indicador, BigDecimal meta);
}
