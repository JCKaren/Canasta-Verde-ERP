package co.edu.udea.canastaverde.application.ia;

import java.util.List;

/**
 * Resultado de una conversación con el modelo.
 *
 * @param texto             respuesta final en lenguaje natural
 * @param herramientasUsadas funciones de negocio que el modelo ejecutó para responder (trazabilidad)
 */
public record ResultadoConversacion(String texto, List<String> herramientasUsadas) {
}
