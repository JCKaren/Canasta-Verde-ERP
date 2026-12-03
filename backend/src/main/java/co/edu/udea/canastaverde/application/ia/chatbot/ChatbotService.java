package co.edu.udea.canastaverde.application.ia.chatbot;

import co.edu.udea.canastaverde.application.dto.request.ChatRequest;
import co.edu.udea.canastaverde.application.dto.response.ChatResponse;
import co.edu.udea.canastaverde.application.ia.ClienteLlm;
import co.edu.udea.canastaverde.application.ia.MotorConversacional;
import co.edu.udea.canastaverde.application.ia.RegistroIa;
import co.edu.udea.canastaverde.application.ia.ResultadoConversacion;
import co.edu.udea.canastaverde.application.support.PeriodoResolver;
import co.edu.udea.canastaverde.domain.config.IaProperties;
import co.edu.udea.canastaverde.domain.exception.BusinessException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tools.jackson.databind.node.ArrayNode;

/**
 * Chatbot empresarial (RF-12, RF-13). Responde preguntas en lenguaje natural consultando los datos reales del ERP
 * mediante function calling; si no hay datos suficientes lo dice explícitamente.
 */
@Service
@RequiredArgsConstructor
public class ChatbotService {

    static final String INSTRUCCION = """
            Eres el asistente virtual del ERP de La Canasta Verde, una cadena de supermercados con sucursales en el
            área metropolitana de Medellín. La fecha de hoy es %s. Los valores monetarios están en pesos colombianos.
            Reglas:
            1. Responde solo preguntas sobre los datos y procesos del ERP: ventas, sucursales, productos, inventario,
               proveedores, órdenes de compra, clientes recurrentes y KPI del dashboard.
            2. Obtén SIEMPRE las cifras llamando a las funciones disponibles. Nunca inventes, estimes ni completes datos.
            3. Si las funciones no devuelven datos suficientes, devuelven un error o la pregunta no se puede responder
               con ellas, responde explícitamente: "No dispongo de información suficiente en el sistema para responder
               esa pregunta" y explica qué dato falta.
            4. Si el usuario no indica periodo, usa el valor por defecto de la función y menciona el periodo usado.
            5. Si el usuario nombra una sucursal o categoría, usa primero listar_sucursales_y_categorias para obtener su id.
            6. Responde en español, de forma breve y clara, con cifras con separador de miles, y menciona de qué
               consulta salen los datos.
            7. Solo consultas: si piden crear, aprobar o modificar algo, indica el módulo del sistema donde se hace.
            8. Las recomendaciones son orientativas y deben ser validadas por una persona.
            """;

    private final MotorConversacional motor;
    private final HerramientasChatbot herramientas;
    private final ClienteLlm clienteLlm;
    private final RegistroIa registro;
    private final PeriodoResolver periodoResolver;
    private final IaProperties properties;
    private final Clock clock;

    public ChatResponse responder(ChatRequest request) {
        ArrayNode contenidos = motor.nuevoHistorial();
        Optional.ofNullable(request.historial()).orElse(List.of()).forEach(mensaje ->
                contenidos.add(motor.mensaje("usuario".equals(mensaje.rol()) ? "user" : "model", mensaje.texto())));
        contenidos.add(motor.mensaje("user", request.mensaje()));
        try {
            ResultadoConversacion resultado = motor.conversar(
                    INSTRUCCION.formatted(periodoResolver.hoy()), contenidos, herramientas.todas());
            registro.exito(properties.chatbot().accion(), properties.chatbot().origen(), "pregunta=\"%s\" funciones=%s"
                    .formatted(request.mensaje(), resultado.herramientasUsadas()));
            return new ChatResponse(resultado.texto(), IaProperties.ETIQUETA, resultado.herramientasUsadas(),
                    clienteLlm.modelo(), LocalDateTime.now(clock));
        } catch (BusinessException e) {
            registro.fallo(properties.chatbot().accion(), properties.chatbot().origen(), "pregunta=\"%s\" error=%s"
                    .formatted(request.mensaje(), e.getMessage()));
            throw e;
        }
    }
}
