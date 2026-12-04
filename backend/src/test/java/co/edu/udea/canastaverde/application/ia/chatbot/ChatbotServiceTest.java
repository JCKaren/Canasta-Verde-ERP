package co.edu.udea.canastaverde.application.ia.chatbot;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import co.edu.udea.canastaverde.application.dto.request.ChatRequest;
import co.edu.udea.canastaverde.application.dto.response.ChatResponse;
import co.edu.udea.canastaverde.application.ia.ClienteLlm;
import co.edu.udea.canastaverde.application.ia.MotorConversacional;
import co.edu.udea.canastaverde.application.ia.RegistroIa;
import co.edu.udea.canastaverde.application.ia.ResultadoConversacion;
import co.edu.udea.canastaverde.application.support.PeriodoResolver;
import co.edu.udea.canastaverde.domain.config.IaProperties;
import co.edu.udea.canastaverde.domain.exception.IaNoDisponibleException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;

@ExtendWith(MockitoExtension.class)
class ChatbotServiceTest {

    @Mock
    private MotorConversacional motor;
    @Mock
    private HerramientasChatbot herramientas;
    @Mock
    private ClienteLlm clienteLlm;
    @Mock
    private RegistroIa registro;
    @Mock
    private PeriodoResolver periodoResolver;

    private final IaProperties properties = new IaProperties(null, 3, null,
            new IaProperties.Chatbot("Chatbot", "CONSULTA_CHATBOT", 40, null), null);
    private ChatbotService chatbot;

    @BeforeEach
    void configurar() {
        chatbot = new ChatbotService(motor, herramientas, clienteLlm, registro, periodoResolver, properties,
                Clock.fixed(Instant.parse("2026-12-02T15:00:00Z"), ZoneId.of("America/Bogota")));
        when(motor.nuevoHistorial()).thenReturn(JsonMapper.builder().build().createArrayNode());
        when(periodoResolver.hoy()).thenReturn(LocalDate.of(2026, 12, 2));
        when(herramientas.todas()).thenReturn(List.of());
    }

    @Test
    void respondeConLaEtiquetaDeIaYRegistraLasFuncionesUsadas() {
        when(motor.conversar(anyString(), any(ArrayNode.class), any())).thenReturn(
                new ResultadoConversacion("La sucursal con menos ventas es Bello.", List.of("resumen_ventas")));
        when(clienteLlm.modelo()).thenReturn("gemini-prueba");

        ChatResponse respuesta = chatbot.responder(new ChatRequest("¿Qué sucursal vende menos?", null));

        assertThat(respuesta.respuesta()).contains("Bello");
        assertThat(respuesta.etiqueta()).isEqualTo(IaProperties.ETIQUETA);
        assertThat(respuesta.herramientasUsadas()).containsExactly("resumen_ventas");
        verify(registro).exito(eq(properties.chatbot().accion()), eq(properties.chatbot().origen()), contains("resumen_ventas"));
    }

    @Test
    void siLaIaFallaPropagaElErrorComprensibleYLoRegistra() {
        when(motor.conversar(anyString(), any(ArrayNode.class), any())).thenThrow(new IaNoDisponibleException());

        assertThatThrownBy(() -> chatbot.responder(new ChatRequest("hola", null)))
                .isInstanceOf(IaNoDisponibleException.class)
                .hasMessage(IaNoDisponibleException.MENSAJE);
        verify(registro).fallo(eq(properties.chatbot().accion()), eq(properties.chatbot().origen()), contains(IaNoDisponibleException.MENSAJE));
    }
}
