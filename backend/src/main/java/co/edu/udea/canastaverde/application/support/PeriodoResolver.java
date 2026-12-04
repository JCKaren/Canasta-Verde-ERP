package co.edu.udea.canastaverde.application.support;

import co.edu.udea.canastaverde.domain.config.BusinessProperties;
import co.edu.udea.canastaverde.domain.exception.BusinessRuleException;
import java.time.Clock;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PeriodoResolver {

    private final Clock clock;
    private final BusinessProperties properties;

    public LocalDate hoy() {
        return LocalDate.now(clock);
    }

    public Periodo ventas(LocalDate desde, LocalDate hasta) {
        return resolver(desde, hasta, hoy().minusDays(properties.consultas().diasVentas()));
    }

    public Periodo bitacora(LocalDate desde, LocalDate hasta) {
        return resolver(desde, hasta, hoy().minusDays(properties.consultas().diasBitacora()));
    }

    public Periodo mesEnCurso(LocalDate desde, LocalDate hasta) {
        return resolver(desde, hasta, hoy().withDayOfMonth(1));
    }

    private Periodo resolver(LocalDate desde, LocalDate hasta, LocalDate desdePorDefecto) {
        LocalDate fin = hasta == null ? hoy() : hasta;
        LocalDate inicio = desde;
        if (inicio == null) {
            inicio = desdePorDefecto.isAfter(fin) ? fin : desdePorDefecto;
        }
        Periodo periodo = new Periodo(inicio, fin);
        int maximo = properties.consultas().maximoDiasPeriodo();
        if (periodo.dias() > maximo) {
            throw new BusinessRuleException("El periodo consultado no puede superar " + maximo + " días");
        }
        return periodo;
    }
}
