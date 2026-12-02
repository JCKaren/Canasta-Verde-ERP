package co.edu.udea.canastaverde.infrastructure.controller;

import co.edu.udea.canastaverde.application.dto.request.DashboardFiltro;
import co.edu.udea.canastaverde.application.dto.response.DashboardResponse;
import co.edu.udea.canastaverde.application.dto.response.KpiResponse;
import co.edu.udea.canastaverde.application.service.DashboardService;
import co.edu.udea.canastaverde.domain.security.Permisos;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
@PreAuthorize(Permisos.DASHBOARD)
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping
    public DashboardResponse generar(@ModelAttribute DashboardFiltro filtro) {
        return dashboardService.generar(filtro);
    }

    @GetMapping("/kpis")
    public List<KpiResponse> kpis(@ModelAttribute DashboardFiltro filtro) {
        return dashboardService.calcularKpis(filtro);
    }
}
