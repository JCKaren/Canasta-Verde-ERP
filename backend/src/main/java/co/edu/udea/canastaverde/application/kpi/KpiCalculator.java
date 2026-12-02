package co.edu.udea.canastaverde.application.kpi;

import co.edu.udea.canastaverde.application.dto.response.KpiResponse;

public interface KpiCalculator {

    int orden();

    KpiResponse calcular(KpiContexto contexto);
}
