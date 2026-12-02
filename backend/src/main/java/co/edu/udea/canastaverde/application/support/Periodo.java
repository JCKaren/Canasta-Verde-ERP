package co.edu.udea.canastaverde.application.support;

import co.edu.udea.canastaverde.domain.exception.BusinessRuleException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

public record Periodo(LocalDate desde, LocalDate hasta) {

    public Periodo {
        if (desde.isAfter(hasta)) {
            throw new BusinessRuleException("La fecha inicial no puede ser posterior a la fecha final");
        }
    }

    public long dias() {
        return ChronoUnit.DAYS.between(desde, hasta) + 1;
    }

    public LocalDateTime inicio() {
        return desde.atStartOfDay();
    }

    public LocalDateTime finExclusivo() {
        return hasta.plusDays(1).atStartOfDay();
    }
}
