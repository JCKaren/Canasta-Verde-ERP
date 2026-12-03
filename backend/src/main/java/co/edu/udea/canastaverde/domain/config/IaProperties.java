package co.edu.udea.canastaverde.domain.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuración del módulo de IA (chatbot y agentes). La API key se lee de la variable de entorno
 * GEMINI_API_KEY y nunca se guarda en el repositorio.
 */
@ConfigurationProperties(prefix = "ia")
public record IaProperties(Gemini gemini, int maximoIteraciones) {

    /** Etiqueta de transparencia que acompaña toda respuesta generada por IA (RNF-11). */
    public static final String ETIQUETA = "Generado por IA – requiere validación";

    public record Gemini(String apiKey, String modelo, String url, int timeoutSegundos) {

        public boolean configurada() {
            return apiKey != null && !apiKey.isBlank();
        }
    }
}
