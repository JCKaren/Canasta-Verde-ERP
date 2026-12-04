package co.edu.udea.canastaverde.domain.config;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuración del módulo de IA (chatbot y agentes). La API key se lee de la variable de entorno
 * GEMINI_API_KEY y nunca se guarda en el repositorio.
 */
@ConfigurationProperties(prefix = "ia")
public record IaProperties(Gemini gemini, int maximoIteraciones, Respuesta respuesta, Chatbot chatbot,
                           Agentes agentes) {

    /** Etiqueta de transparencia que acompaña toda respuesta generada por IA (RNF-11). */
    public static final String ETIQUETA = "Generado por IA – requiere validación";

    public record Gemini(String apiKey, String modelo, String url, int timeoutSegundos,
                         int timeoutConexionSegundos, int reintentos, int pausaReintentoSegundos,
                         int maximoLog, List<Integer> codigosReintento, int codigoLimite) {

        public boolean configurada() {
            return apiKey != null && !apiKey.isBlank();
        }
    }

    public record Respuesta(String sinInformacion, String funcionInexistente, String errorEjecucion) {
    }

    public record Chatbot(String origen, String accion, int maximoResultados, Mensaje mensaje) {

        public record Mensaje(String fechaInvalida, String idInvalido, String parametroFaltante) {
        }
    }

    public record Agentes(Inventario inventario, Comercial comercial) {

        public record Inventario(String nombre, String accionAnalisis, String accionBorradores,
                                 int pesoAgotado, int pesoDeficit, int umbralAlta, int umbralMedia,
                                 double ajusteAlza, int maximoParaIa, int puntajeMaximo,
                                 int tendenciaCreciente, int tendenciaNuevo, int tendenciaEstable,
                                 int tendenciaDecreciente, int tendenciaSinVentas) {
        }

        public record Comercial(String nombre, String accionAnalisis, String accionConsultaEntreAgentes,
                                BigDecimal umbralTendencia, int maximoListado) {
        }
    }
}
