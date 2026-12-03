package co.edu.udea.canastaverde.application.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Pregunta al chatbot. El historial es opcional y permite preguntas de seguimiento
 * ("¿y en Bello?"); el frontend lo envía con los últimos mensajes de la conversación.
 */
public record ChatRequest(
        @NotBlank(message = "La pregunta es obligatoria")
        @Size(max = 1000, message = "La pregunta admite máximo 1000 caracteres")
        String mensaje,

        @Size(max = 20, message = "El historial admite máximo 20 mensajes")
        List<@Valid @NotNull MensajeChat> historial) {

    public record MensajeChat(
            @NotBlank(message = "El rol es obligatorio")
            @Pattern(regexp = "usuario|asistente", message = "El rol debe ser 'usuario' o 'asistente'")
            String rol,

            @NotBlank(message = "El texto del mensaje es obligatorio")
            @Size(max = 4000, message = "Cada mensaje del historial admite máximo 4000 caracteres")
            String texto) {
    }
}
