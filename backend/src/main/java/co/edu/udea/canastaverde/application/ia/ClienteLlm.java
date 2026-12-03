package co.edu.udea.canastaverde.application.ia;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * Puerto hacia el modelo de lenguaje. La implementación real ({@code GeminiClienteLlm}) vive en la capa de
 * infraestructura; en las pruebas se reemplaza por un doble que devuelve respuestas fijas.
 */
public interface ClienteLlm {

    /**
     * Envía una solicitud con el formato de {@code generateContent} de Gemini y devuelve la respuesta cruda.
     *
     * @throws co.edu.udea.canastaverde.domain.exception.IaNoDisponibleException si el servicio falla
     */
    JsonNode generar(ObjectNode solicitud);

    /** Nombre del modelo usado, para mostrarlo en las respuestas. */
    String modelo();
}
