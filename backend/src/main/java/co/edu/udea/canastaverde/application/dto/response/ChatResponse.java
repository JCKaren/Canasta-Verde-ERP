package co.edu.udea.canastaverde.application.dto.response;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Respuesta del chatbot.
 *
 * @param herramientasUsadas consultas del ERP que el modelo ejecutó para responder
 */
public record ChatResponse(String respuesta, String etiqueta, List<String> herramientasUsadas, String modelo,
                           LocalDateTime generadoEn) {
}
