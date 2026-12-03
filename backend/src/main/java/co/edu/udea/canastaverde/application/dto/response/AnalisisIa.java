package co.edu.udea.canastaverde.application.dto.response;

import co.edu.udea.canastaverde.domain.config.IaProperties;

/**
 * Parte de la respuesta redactada por el modelo de lenguaje. Siempre lleva la etiqueta de transparencia (RNF-11).
 * Si la IA no está disponible, {@code iaDisponible} es falso y el texto lo indica (RNF-08).
 */
public record AnalisisIa(String texto, boolean iaDisponible, String etiqueta, String modelo) {

    public static AnalisisIa generado(String texto, String modelo) {
        return new AnalisisIa(texto, true, IaProperties.ETIQUETA, modelo);
    }

    public static AnalisisIa noDisponible(String motivo) {
        return new AnalisisIa(motivo + ". Se muestran solo los resultados calculados por el agente.", false,
                IaProperties.ETIQUETA, null);
    }
}
