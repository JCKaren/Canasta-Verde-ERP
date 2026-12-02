package co.edu.udea.canastaverde.application.dto.request;

import co.edu.udea.canastaverde.application.kpi.Granularidad;
import java.time.LocalDate;

public record DashboardFiltro(
        LocalDate fechaInicio,
        LocalDate fechaFin,
        Long sucursalId,
        Long categoriaId,
        Granularidad granularidad) {
}
