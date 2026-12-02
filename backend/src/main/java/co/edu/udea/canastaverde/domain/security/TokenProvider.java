package co.edu.udea.canastaverde.domain.security;

import java.time.Instant;
import java.util.Optional;

public interface TokenProvider {

    String generar(UsuarioAutenticado usuario);

    Optional<UsuarioAutenticado> validar(String token);

    Instant expiracion(String token);
}
