package co.edu.udea.canastaverde.domain.security;

import co.edu.udea.canastaverde.domain.config.SecurityProperties;
import co.edu.udea.canastaverde.domain.entity.enums.Rol;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Component;

@Component
public class JwtTokenProvider implements TokenProvider {

    private static final String CLAIM_ID = "uid";
    private static final String CLAIM_NOMBRE = "nombre";
    private static final String CLAIM_ROL = "rol";
    private static final String CLAIM_SUCURSAL = "sucursal";

    private final SecretKey clave;
    private final Duration vigencia;
    private final Clock clock;

    public JwtTokenProvider(SecurityProperties properties, Clock clock) {
        this.clave = Keys.hmacShaKeyFor(Decoders.BASE64.decode(properties.jwt().secret()));
        this.vigencia = Duration.ofMinutes(properties.jwt().expirationMinutes());
        this.clock = clock;
    }

    @Override
    public String generar(UsuarioAutenticado usuario) {
        Instant ahora = clock.instant();
        return Jwts.builder()
                .subject(usuario.email())
                .claim(CLAIM_ID, usuario.id())
                .claim(CLAIM_NOMBRE, usuario.nombre())
                .claim(CLAIM_ROL, usuario.rol().name())
                .claim(CLAIM_SUCURSAL, usuario.sucursalId())
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plus(vigencia)))
                .signWith(clave)
                .compact();
    }

    @Override
    public Optional<UsuarioAutenticado> validar(String token) {
        try {
            Claims claims = leer(token);
            return Optional.of(new UsuarioAutenticado(
                    claims.get(CLAIM_ID, Long.class),
                    claims.getSubject(),
                    claims.get(CLAIM_NOMBRE, String.class),
                    Rol.valueOf(claims.get(CLAIM_ROL, String.class)),
                    claims.get(CLAIM_SUCURSAL, Long.class)));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    @Override
    public Instant expiracion(String token) {
        return leer(token).getExpiration().toInstant();
    }

    private Claims leer(String token) {
        return Jwts.parser()
                .verifyWith(clave)
                .clock(() -> Date.from(clock.instant()))
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
