error id: file:///C:/Github___/Canasta-Verde-ERP/backend/src/main/java/co/edu/udea/canastaverde/infrastructure/ia/GeminiClienteLlm.java:IaProperties/Gemini#
file:///C:/Github___/Canasta-Verde-ERP/backend/src/main/java/co/edu/udea/canastaverde/infrastructure/ia/GeminiClienteLlm.java
empty definition using pc, found symbol in pc: IaProperties/Gemini#
empty definition using semanticdb
empty definition using fallback
non-local guesses:

offset: 1165
uri: file:///C:/Github___/Canasta-Verde-ERP/backend/src/main/java/co/edu/udea/canastaverde/infrastructure/ia/GeminiClienteLlm.java
text:
```scala
package co.edu.udea.canastaverde.infrastructure.ia;

import co.edu.udea.canastaverde.application.ia.ClienteLlm;
import co.edu.udea.canastaverde.domain.config.IaProperties;
import co.edu.udea.canastaverde.domain.exception.IaNoDisponibleException;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

/**
 * Cliente HTTP de la API de Gemini ({@code models/{modelo}:generateContent}).
 * La API key viaja en el encabezado {@code x-goog-api-key}, nunca en la URL ni en los logs.
 */
@Slf4j
@Component
public class GeminiClienteLlm implements ClienteLlm {

    private static final int MAXIMO_LOG = 300;
    private static final int REINTENTOS = 2;
    private static final Duration PAUSA_REINTENTO = Duration.ofSeconds(2);

    private final IaProperties.@@Gemini configuracion;
    private final ObjectMapper mapper;
    private final HttpClient http;

    public GeminiClienteLlm(IaProperties properties, ObjectMapper mapper) {
        this.configuracion = properties.gemini();
        this.mapper = mapper;
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    @Override
    public JsonNode generar(ObjectNode solicitud) {
        if (!configuracion.configurada()) {
            throw new IaNoDisponibleException(IaNoDisponibleException.MENSAJE
                    + ": falta configurar GEMINI_API_KEY en el archivo .env");
        }
        HttpRequest peticion = HttpRequest.newBuilder(URI.create(
                        configuracion.url() + "/models/" + configuracion.modelo() + ":generateContent"))
                .timeout(Duration.ofSeconds(configuracion.timeoutSegundos()))
                .header("Content-Type", "application/json")
                .header("x-goog-api-key", configuracion.apiKey())
                .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(solicitud)))
                .build();
        try {
            HttpResponse<String> respuesta = http.send(peticion, HttpResponse.BodyHandlers.ofString());
            for (int intento = 1; intento <= REINTENTOS && esTemporal(respuesta.statusCode()); intento++) {
                // La capa gratuita a veces responde 503 (modelo saturado): se reintenta tras una pausa corta
                log.warn("Gemini respondió HTTP {}; reintento {} de {}", respuesta.statusCode(), intento, REINTENTOS);
                Thread.sleep(PAUSA_REINTENTO.multipliedBy(intento).toMillis());
                respuesta = http.send(peticion, HttpResponse.BodyHandlers.ofString());
            }
            int estado = respuesta.statusCode();
            if (estado == 429) {
                throw new IaNoDisponibleException(IaNoDisponibleException.MENSAJE
                        + ": se alcanzó el límite de solicitudes de la capa gratuita, intente de nuevo en un minuto");
            }
            if (estado < 200 || estado >= 300) {
                log.error("Gemini respondió HTTP {}: {}", estado, recortar(respuesta.body()));
                throw new IaNoDisponibleException();
            }
            return mapper.readTree(respuesta.body());
        } catch (IOException | JacksonException e) {
            log.error("No fue posible comunicarse con Gemini: {}", e.getMessage());
            throw new IaNoDisponibleException();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IaNoDisponibleException();
        }
    }

    @Override
    public String modelo() {
        return configuracion.modelo();
    }

    private static boolean esTemporal(int estado) {
        return estado == 500 || estado == 503;
    }

    private String recortar(String texto) {
        return texto == null || texto.length() <= MAXIMO_LOG ? texto : texto.substring(0, MAXIMO_LOG) + "...";
    }
}

```


#### Short summary: 

empty definition using pc, found symbol in pc: IaProperties/Gemini#