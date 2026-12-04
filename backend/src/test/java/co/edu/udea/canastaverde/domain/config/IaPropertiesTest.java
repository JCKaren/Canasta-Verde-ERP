package co.edu.udea.canastaverde.domain.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;
import org.springframework.boot.env.PropertiesPropertySourceLoader;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.ClassPathResource;

class IaPropertiesTest {

    @Test
    @SuppressWarnings("unchecked")
    void enlazaLasPropiedadesDeIaDesdeApplicationProperties() throws IOException {
        PropertySource<?> fuente = new PropertiesPropertySourceLoader()
                .load("application", new ClassPathResource("application.properties")).getFirst();
        IaProperties propiedades = new Binder(new MapConfigurationPropertySource(
                (Map<String, Object>) fuente.getSource()))
                .bind("ia", IaProperties.class).get();

        assertThat(propiedades.gemini().timeoutConexionSegundos()).isEqualTo(10);
        assertThat(propiedades.gemini().reintentos()).isEqualTo(2);
        assertThat(propiedades.gemini().codigosReintento()).containsExactly(500, 503);
        assertThat(propiedades.respuesta().sinInformacion()).contains("información");
        assertThat(propiedades.chatbot().origen()).isEqualTo("Chatbot");
        assertThat(propiedades.chatbot().mensaje().parametroFaltante()).contains("parámetro");
        assertThat(propiedades.agentes().inventario().pesoAgotado()).isEqualTo(35);
        assertThat(propiedades.agentes().inventario().ajusteAlza()).isEqualTo(1.2);
        assertThat(propiedades.agentes().comercial().umbralTendencia()).isEqualByComparingTo("15");
    }
}
