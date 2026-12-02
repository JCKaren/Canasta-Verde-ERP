package co.edu.udea.canastaverde.application.kpi;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class Porcentajes {

    private static final BigDecimal CIEN = BigDecimal.valueOf(100);
    private static final int ESCALA = 2;

    private Porcentajes() {
    }

    public static BigDecimal calcular(long parte, long total) {
        return calcular(BigDecimal.valueOf(parte), BigDecimal.valueOf(total));
    }

    public static BigDecimal calcular(BigDecimal parte, BigDecimal total) {
        if (total == null || total.signum() == 0) {
            return null;
        }
        return parte.multiply(CIEN).divide(total, ESCALA, RoundingMode.HALF_UP);
    }

    public static BigDecimal variacion(BigDecimal actual, BigDecimal anterior) {
        if (anterior == null || anterior.signum() == 0) {
            return null;
        }
        return calcular(actual.subtract(anterior), anterior);
    }
}
