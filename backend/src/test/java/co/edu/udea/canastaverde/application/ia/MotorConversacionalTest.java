package co.edu.udea.canastaverde.application.ia;

import static org.assertj.core.api.Assertions.assertThat;

import co.edu.udea.canastaverde.domain.config.IaProperties;
import co.edu.udea.canastaverde.domain.exception.BusinessRuleException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

class MotorConversacionalTest {

    private final ObjectMapper mapper = JsonMapper.builder().build();
    private final IaProperties properties = new IaProperties(
            new IaProperties.Gemini("clave", "modelo-prueba", "http://localhost", 5, 10, 2, 2, 300,
                    List.of(500, 503), 429),
            3,
            new IaProperties.Respuesta("No dispongo de información suficiente para responder en este momento.",
                    "La función '%s' no existe", "No fue posible ejecutar la consulta '%s'"),
            null, null);
    private ClienteFalso cliente;
    private MotorConversacional motor;

    @BeforeEach
    void configurar() {
        cliente = new ClienteFalso();
        motor = new MotorConversacional(cliente, mapper, properties);
    }

    @Test
    void ejecutaLaFuncionQuePideElModeloYLeDevuelveElResultado() {
        cliente.responder("""
                {"candidates":[{"content":{"role":"model","parts":[
                  {"functionCall":{"id":"c1","name":"ventas_totales","args":{"sucursalId":2}}}]}}]}""");
        cliente.responder("""
                {"candidates":[{"content":{"role":"model","parts":[{"text":"Las ventas fueron 1.000 COP."}]}}]}""");
        List<Long> sucursalesConsultadas = new ArrayList<>();
        Herramienta ventas = new Herramienta("ventas_totales", "Ventas", null, argumentos -> {
            sucursalesConsultadas.add(argumentos.get("sucursalId").asLong());
            return Map.of("total", 1000);
        });

        ResultadoConversacion resultado = motor.conversar("instruccion", historial("¿Ventas de Envigado?"), List.of(ventas));

        assertThat(resultado.texto()).isEqualTo("Las ventas fueron 1.000 COP.");
        assertThat(resultado.herramientasUsadas()).containsExactly("ventas_totales");
        assertThat(sucursalesConsultadas).containsExactly(2L);
        JsonNode respuestaFuncion = cliente.solicitudes.get(1).path("contents").path(2).path("parts").path(0)
                .path("functionResponse");
        assertThat(respuestaFuncion.path("id").asString()).isEqualTo("c1");
        assertThat(respuestaFuncion.path("name").asString()).isEqualTo("ventas_totales");
        assertThat(respuestaFuncion.path("response").path("resultado").path("total").asInt()).isEqualTo(1000);
    }

    @Test
    void declaraLasFuncionesEnLaSolicitud() {
        cliente.responder("""
                {"candidates":[{"content":{"role":"model","parts":[{"text":"Hola"}]}}]}""");
        Herramienta herramienta = new Herramienta("buscar", "Busca", Herramienta.objeto(
                Map.of("texto", Herramienta.texto("Texto")), "texto"), argumentos -> "ok");

        motor.conversar("instruccion", historial("hola"), List.of(herramienta));

        JsonNode declaracion = cliente.solicitudes.getFirst().path("tools").path(0).path("functionDeclarations").path(0);
        assertThat(declaracion.path("name").asString()).isEqualTo("buscar");
        assertThat(declaracion.path("parameters").path("required").path(0).asString()).isEqualTo("texto");
        assertThat(cliente.solicitudes.getFirst().path("systemInstruction").path("parts").path(0).path("text")
                .asString()).isEqualTo("instruccion");
    }

    @Test
    void devuelveElErrorDeNegocioAlModeloEnLugarDeFallar() {
        cliente.responder("""
                {"candidates":[{"content":{"role":"model","parts":[{"functionCall":{"name":"falla","args":{}}}]}}]}""");
        cliente.responder("""
                {"candidates":[{"content":{"role":"model","parts":[{"text":"No dispongo de información suficiente."}]}}]}""");
        Herramienta falla = new Herramienta("falla", "Falla", null, argumentos -> {
            throw new BusinessRuleException("La sucursal no existe");
        });

        ResultadoConversacion resultado = motor.conversar("instruccion", historial("x"), List.of(falla));

        JsonNode respuesta = cliente.solicitudes.get(1).path("contents").path(2).path("parts").path(0)
                .path("functionResponse").path("response");
        assertThat(respuesta.path("error").asString()).isEqualTo("La sucursal no existe");
        assertThat(resultado.texto()).contains("No dispongo");
    }

    @Test
    void informaFaltaDeDatosSiElModeloNoDevuelveCandidatos() {
        cliente.responder("{\"promptFeedback\":{\"blockReason\":\"OTHER\"}}");

        ResultadoConversacion resultado = motor.conversar("instruccion", historial("x"), List.of());

        assertThat(resultado.texto()).isEqualTo(properties.respuesta().sinInformacion());
    }

    @Test
    void detieneElCicloAlAlcanzarElMaximoDeIteraciones() {
        for (int i = 0; i < 5; i++) {
            cliente.responder("""
                    {"candidates":[{"content":{"role":"model","parts":[{"functionCall":{"name":"eco","args":{}}}]}}]}""");
        }
        Herramienta eco = new Herramienta("eco", "Eco", null, argumentos -> "eco");

        ResultadoConversacion resultado = motor.conversar("instruccion", historial("x"), List.of(eco));

        assertThat(cliente.solicitudes).hasSize(3);
        assertThat(resultado.texto()).isEqualTo(properties.respuesta().sinInformacion());
    }

    @Test
    void ignoraLasPartesDePensamientoDelModelo() {
        cliente.responder("""
                {"candidates":[{"content":{"role":"model","parts":[
                  {"text":"razonamiento interno","thought":true},{"text":"Respuesta final"}]}}]}""");

        assertThat(motor.generarTexto("instruccion", "hola")).isEqualTo("Respuesta final");
    }

    private ArrayNode historial(String pregunta) {
        ArrayNode contenidos = motor.nuevoHistorial();
        contenidos.add(motor.mensaje("user", pregunta));
        return contenidos;
    }

    private class ClienteFalso implements ClienteLlm {

        private final Deque<String> respuestas = new ArrayDeque<>();
        private final List<JsonNode> solicitudes = new ArrayList<>();

        void responder(String json) {
            respuestas.add(json);
        }

        @Override
        public JsonNode generar(ObjectNode solicitud) {
            solicitudes.add(solicitud.deepCopy());
            return mapper.readTree(respuestas.removeFirst());
        }

        @Override
        public String modelo() {
            return "modelo-prueba";
        }
    }
}
