package co.edu.udea.canastaverde.application.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record DashboardResponse(FiltroAplicado filtro,
                                LocalDateTime generadoEn,
                                List<KpiResponse> kpis,
                                GraficosResponse graficos,
                                List<String> interpretacion) {

    public record FiltroAplicado(LocalDate fechaInicio, LocalDate fechaFin, Long sucursalId, Long categoriaId) {
    }
}
