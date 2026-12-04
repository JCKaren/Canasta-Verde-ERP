package co.edu.udea.canastaverde.application.ia;

import co.edu.udea.canastaverde.domain.config.IaProperties;
import co.edu.udea.canastaverde.domain.exception.BusinessException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * Ciclo de function calling con el modelo:
 * <ol>
 *   <li>Envía la conversación y la lista de herramientas disponibles.</li>
 *   <li>Si el modelo pide una o varias funciones, las ejecuta en el backend y le devuelve los resultados.</li>
 *   <li>Repite hasta que el modelo responda con texto o se alcance el máximo de iteraciones.</li>
 * </ol>
 * Así el modelo no inventa cifras: todas salen de las consultas del ERP.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MotorConversacional {

    private static final String PARTES = "parts";
    private static final String ERROR = "error";

    private final ClienteLlm clienteLlm;
    private final ObjectMapper mapper;
    private final IaProperties properties;

    /** Genera texto a partir de una instrucción y un mensaje, sin herramientas (lo usan los agentes). */
    public String generarTexto(String instruccionSistema, String mensaje) {
        ArrayNode contenidos = mapper.createArrayNode();
        contenidos.add(mensaje("user", mensaje));
        return conversar(instruccionSistema, contenidos, List.of()).texto();
    }

    /**
     * Ejecuta la conversación permitiendo que el modelo invoque las herramientas indicadas.
     *
     * @param contenidos historial en formato Gemini (roles user/model); se modifica al agregar los turnos nuevos
     */
    public ResultadoConversacion conversar(String instruccionSistema, ArrayNode contenidos,
                                           List<Herramienta> herramientas) {
        Map<String, Herramienta> porNombre = herramientas.stream()
                .collect(Collectors.toMap(Herramienta::nombre, Function.identity()));
        List<String> usadas = new ArrayList<>();

        for (int iteracion = 0; iteracion < properties.maximoIteraciones(); iteracion++) {
            JsonNode respuesta = clienteLlm.generar(solicitud(instruccionSistema, contenidos, herramientas));
            JsonNode contenidoModelo = respuesta.path("candidates").path(0).path("content");
            if (contenidoModelo.isMissingNode()) {
                log.warn("El modelo no devolvió candidatos: {}", respuesta.path("promptFeedback"));
                return new ResultadoConversacion(sinRespuesta(), usadas);
            }

            List<JsonNode> llamadas = llamadasDeFuncion(contenidoModelo);
            if (llamadas.isEmpty()) {
                String respuestaFinal = textoDe(contenidoModelo);
                return new ResultadoConversacion(respuestaFinal.isEmpty() ? sinRespuesta() : respuestaFinal, usadas);
            }

            // Se agrega el turno del modelo tal como llegó (conserva las firmas de pensamiento de Gemini 3)
            contenidos.add(contenidoModelo.deepCopy());
            responderLlamadas(contenidos, llamadas, porNombre, usadas);
        }
        log.warn("Se alcanzó el máximo de {} iteraciones de function calling", properties.maximoIteraciones());
        return new ResultadoConversacion(sinRespuesta(), usadas);
    }

    private List<JsonNode> llamadasDeFuncion(JsonNode contenidoModelo) {
        List<JsonNode> llamadas = new ArrayList<>();
        for (JsonNode parte : contenidoModelo.path(PARTES)) {
            if (parte.has("functionCall")) {
                llamadas.add(parte.get("functionCall"));
            }
        }
        return llamadas;
    }

    private String textoDe(JsonNode contenidoModelo) {
        StringBuilder texto = new StringBuilder();
        for (JsonNode parte : contenidoModelo.path(PARTES)) {
            if (parte.has("text") && !parte.path("thought").asBoolean(false)) {
                texto.append(parte.get("text").asString());
            }
        }
        return texto.toString().trim();
    }

    private void responderLlamadas(ArrayNode contenidos, List<JsonNode> llamadas,
                                   Map<String, Herramienta> porNombre, List<String> usadas) {
        ObjectNode turnoFunciones = contenidos.addObject();
        turnoFunciones.put("role", "user");
        ArrayNode partesRespuesta = turnoFunciones.putArray(PARTES);
        for (JsonNode llamada : llamadas) {
            String nombre = llamada.path("name").asString();
            usadas.add(nombre);
            ObjectNode respuestaFuncion = partesRespuesta.addObject().putObject("functionResponse");
            respuestaFuncion.put("name", nombre);
            if (llamada.has("id")) {
                respuestaFuncion.put("id", llamada.get("id").asString());
            }
            respuestaFuncion.set("response", ejecutar(porNombre.get(nombre), nombre, llamada.path("args")));
        }
    }

    public ObjectNode mensaje(String rol, String texto) {
        ObjectNode nodo = mapper.createObjectNode();
        nodo.put("role", rol);
        nodo.putArray(PARTES).addObject().put("text", texto);
        return nodo;
    }

    public ArrayNode nuevoHistorial() {
        return mapper.createArrayNode();
    }

    private ObjectNode ejecutar(Herramienta herramienta, String nombre, JsonNode argumentos) {
        ObjectNode resultado = mapper.createObjectNode();
        if (herramienta == null) {
            resultado.put(ERROR, properties.respuesta().funcionInexistente().formatted(nombre));
            return resultado;
        }
        try {
            Object datos = herramienta.accion().apply(argumentos);
            resultado.set("resultado", mapper.valueToTree(datos));
        } catch (BusinessException e) {
            // Errores de negocio (sucursal inexistente, periodo inválido...) se devuelven al modelo para que los explique
            resultado.put(ERROR, e.getMessage());
        } catch (RuntimeException e) {
            log.error("Fallo al ejecutar la herramienta {}", nombre, e);
            resultado.put(ERROR, properties.respuesta().errorEjecucion().formatted(nombre));
        }
        return resultado;
    }

    private String sinRespuesta() {
        return properties.respuesta().sinInformacion();
    }

    private ObjectNode solicitud(String instruccionSistema, ArrayNode contenidos, List<Herramienta> herramientas) {
        ObjectNode solicitud = mapper.createObjectNode();
        solicitud.putObject("systemInstruction").putArray(PARTES).addObject().put("text", instruccionSistema);
        solicitud.set("contents", contenidos);
        if (!herramientas.isEmpty()) {
            ArrayNode declaraciones = solicitud.putArray("tools").addObject().putArray("functionDeclarations");
            herramientas.forEach(herramienta -> {
                ObjectNode declaracion = declaraciones.addObject();
                declaracion.put("name", herramienta.nombre());
                declaracion.put("description", herramienta.descripcion());
                if (herramienta.parametros() != null) {
                    declaracion.set("parameters", mapper.valueToTree(herramienta.parametros()));
                }
            });
        }
        return solicitud;
    }
}
