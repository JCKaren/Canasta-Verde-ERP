package co.edu.udea.canastaverde.application.service;

import co.edu.udea.canastaverde.application.dto.request.DashboardFiltro;
import co.edu.udea.canastaverde.application.dto.response.DashboardResponse;
import co.edu.udea.canastaverde.application.dto.response.KpiResponse;
import java.util.List;

public interface DashboardService {

    DashboardResponse generar(DashboardFiltro filtro);

    List<KpiResponse> calcularKpis(DashboardFiltro filtro);
}
