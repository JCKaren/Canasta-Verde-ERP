package co.edu.udea.canastaverde.domain.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "security")
public record SecurityProperties(Jwt jwt, Cors cors) {

    public record Jwt(String secret, long expirationMinutes) {
}

    public record Cors(List<String> allowedOrigins) {
    }
}
