package co.edu.udea.canastaverde.application.service.impl;

import co.edu.udea.canastaverde.application.dto.request.LoginRequest;
import co.edu.udea.canastaverde.application.dto.response.LoginResponse;
import co.edu.udea.canastaverde.application.dto.response.UsuarioResponse;
import co.edu.udea.canastaverde.application.service.AuthService;
import co.edu.udea.canastaverde.application.service.BitacoraService;
import co.edu.udea.canastaverde.application.support.Recursos;
import co.edu.udea.canastaverde.domain.entity.Sucursal;
import co.edu.udea.canastaverde.domain.entity.Usuario;
import co.edu.udea.canastaverde.domain.entity.enums.ResultadoRegistro;
import co.edu.udea.canastaverde.domain.entity.enums.TipoRegistro;
import co.edu.udea.canastaverde.domain.exception.InvalidCredentialsException;
import co.edu.udea.canastaverde.domain.repository.UsuarioRepository;
import co.edu.udea.canastaverde.domain.security.CurrentUserProvider;
import co.edu.udea.canastaverde.domain.security.TokenProvider;
import co.edu.udea.canastaverde.domain.security.UsuarioAutenticado;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final String ACCION_LOGIN = "INICIO_SESION";
    private static final String ENTIDAD = "Usuario";

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenProvider tokenProvider;
    private final CurrentUserProvider currentUserProvider;
    private final BitacoraService bitacoraService;

    @Override
    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        String email = request.email().trim();
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(email)
                .filter(Usuario::isActivo)
                .filter(encontrado -> passwordEncoder.matches(request.password(), encontrado.getPasswordHash()))
                .orElseThrow(() -> rechazar(email));
        String token = tokenProvider.generar(autenticado(usuario));
        bitacoraService.registrarComo(usuario.getEmail(), TipoRegistro.SEGURIDAD, ACCION_LOGIN, ENTIDAD, "Inicio de sesión con rol " + usuario.getRol(), ResultadoRegistro.EXITO);
        return LoginResponse.bearer(token, tokenProvider.expiracion(token), UsuarioResponse.from(usuario));
    }

    @Override
    @Transactional(readOnly = true)
    public UsuarioResponse perfilActual() {
        Long id = currentUserProvider.actual().id();
        return UsuarioResponse.from(Recursos.obtener(usuarioRepository, id, ENTIDAD));
    }

    private InvalidCredentialsException rechazar(String email) {
        bitacoraService.registrarComo(email, TipoRegistro.SEGURIDAD, ACCION_LOGIN, ENTIDAD,"Credenciales inválidas o usuario inactivo", ResultadoRegistro.FALLO);
        return new InvalidCredentialsException();
    }

    private UsuarioAutenticado autenticado(Usuario usuario) {
        Long sucursalId = Optional.ofNullable(usuario.getSucursal()).map(Sucursal::getId).orElse(null);
        return new UsuarioAutenticado(usuario.getId(), usuario.getEmail(), usuario.getNombre(), usuario.getRol(),sucursalId);
    }
}
