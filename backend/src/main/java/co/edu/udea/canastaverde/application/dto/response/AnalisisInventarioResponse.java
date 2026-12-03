package co.edu.udea.canastaverde.application.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** Resultado del agente analista de inventario. */
public record AnalisisInventarioResponse(String agente,
                                         Long sucursalId,
                                         Long categoriaId,
                                         List<String> criterios,
                                         List<RecomendacionReposicion> recomendaciones,
                                         List<Map<String, Object>> productosBajaRotacion,
                                         InteraccionAgentes interaccion,
                                         AnalisisIa analisis,
                                         LocalDateTime generadoEn) {

    /**
     * Evidencia de la colaboración entre agentes (RF-16): qué le pidió el agente de inventario al agente comercial
     * y qué recibió.
     */
    public record InteraccionAgentes(String agenteConsultado, String consulta, LocalDate fechaInicio,
                                     LocalDate fechaFin, int productosConTendencia, long productosEnAlza,
                                     long productosEnBaja) {
    }
}
