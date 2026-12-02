package co.edu.udea.canastaverde.domain.security;

import java.util.Optional;

public interface CurrentUserProvider {

    UsuarioAutenticado actual();

    Optional<UsuarioAutenticado> buscarActual();
}
