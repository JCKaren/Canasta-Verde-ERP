package co.edu.udea.canastaverde.application.dto.request;

import java.time.LocalDate;

/** Parámetros del agente analista comercial. Todos son opcionales (por defecto, últimos 30 días y todas las sucursales). */
public record AnalisisComercialRequest(LocalDate fechaInicio, LocalDate fechaFin, Long sucursalId) {

    public static AnalisisComercialRequest vacio() {
        return new AnalisisComercialRequest(null, null, null);
    }
}
