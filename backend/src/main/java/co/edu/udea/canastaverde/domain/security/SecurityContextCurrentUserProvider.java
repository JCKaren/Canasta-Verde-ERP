package co.edu.udea.canastaverde.domain.security;

import java.util.Optional;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class SecurityContextCurrentUserProvider implements CurrentUserProvider {

    @Override
    public UsuarioAutenticado actual() {
        return buscarActual().orElseThrow(() -> new AuthenticationCredentialsNotFoundException("Sesión no válida"));
    }

    @Override
    public Optional<UsuarioAutenticado> buscarActual() {
        return Optional.ofNullable(SecurityContextHolder.getContext().getAuthentication())
            .map(Authentication::getPrincipal)
            .filter(UsuarioAutenticado.class::isInstance)
            .map(UsuarioAutenticado.class::cast);
    }
}
