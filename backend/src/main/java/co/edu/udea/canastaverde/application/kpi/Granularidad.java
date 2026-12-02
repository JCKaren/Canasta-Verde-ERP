package co.edu.udea.canastaverde.application.kpi;

import co.edu.udea.canastaverde.domain.config.BusinessProperties;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;

public enum Granularidad {
    DIA {
        @Override
        public LocalDate agrupar(LocalDate fecha) {
            return fecha;
        }
    },
    SEMANA {
        @Override
        public LocalDate agrupar(LocalDate fecha) {
            return fecha.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        }
    },
    MES {
        @Override
        public LocalDate agrupar(LocalDate fecha) {
            return fecha.withDayOfMonth(1);
        }
    };

    public abstract LocalDate agrupar(LocalDate fecha);

    public static Granularidad sugerida(long dias, BusinessProperties.Dashboard umbrales) {
        if (dias <= umbrales.maximoDiasGranularidadDiaria()) {
            return DIA;
        }
        return dias <= umbrales.maximoDiasGranularidadSemanal() ? SEMANA : MES;
    }
}
