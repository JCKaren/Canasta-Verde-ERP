package co.edu.udea.canastaverde.application.kpi;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

public record KpiContexto(LocalDate desde, LocalDate hasta, Long sucursalId, Long categoriaId, LocalDate hoy) {

    public LocalDateTime inicio() {
        return desde.atStartOfDay();
    }

    public LocalDateTime finExclusivo() {
        return hasta.plusDays(1).atStartOfDay();
    }

    public long dias() {
        return ChronoUnit.DAYS.between(desde, hasta) + 1;
    }

    public KpiContexto periodoAnterior() {
        LocalDate nuevoHasta = desde.minusDays(1);
        return new KpiContexto(nuevoHasta.minusDays(dias() - 1), nuevoHasta, sucursalId, categoriaId, hoy);
    }

    public LocalDate fechaCorte() {
        return hasta.isAfter(hoy) ? hoy : hasta;
    }

    public String descripcionPeriodo() {
        return desde + " a " + hasta;
    }
}
