package co.edu.udea.canastaverde.application.service.impl;

import co.edu.udea.canastaverde.application.audit.Auditable;
import co.edu.udea.canastaverde.application.dto.request.UsuarioRequest;
import co.edu.udea.canastaverde.application.dto.response.UsuarioResponse;
import co.edu.udea.canastaverde.application.service.UsuarioService;
import co.edu.udea.canastaverde.application.support.Recursos;
import co.edu.udea.canastaverde.domain.entity.Sucursal;
import co.edu.udea.canastaverde.domain.entity.Usuario;
import co.edu.udea.canastaverde.domain.exception.BusinessRuleException;
import co.edu.udea.canastaverde.domain.exception.DuplicateResourceException;
import co.edu.udea.canastaverde.domain.repository.SucursalRepository;
import co.edu.udea.canastaverde.domain.repository.UsuarioRepository;
import co.edu.udea.canastaverde.domain.security.CurrentUserProvider;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UsuarioServiceImpl implements UsuarioService {

    private static final String ENTIDAD = "Usuario";

    private final UsuarioRepository usuarioRepository;
    private final SucursalRepository sucursalRepository;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUserProvider currentUserProvider;

    @Override
    @Transactional
    @Auditable(accion = "CREAR", entidad = ENTIDAD)
    public UsuarioResponse crear(UsuarioRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (usuarioRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException(ENTIDAD, "correo", email);
        }
        Usuario usuario = Usuario.builder()
                .nombre(request.nombre().trim())
                .email(email)
                .passwordHash(passwordEncoder.encode(request.password()))
                .rol(request.rol())
                .sucursal(resolverSucursal(request))
                .build();
        return UsuarioResponse.from(usuarioRepository.save(usuario));
    }

    @Override
    @Transactional(readOnly = true)
    public List<UsuarioResponse> listar() {
        return usuarioRepository.findAllByOrderByNombre().stream().map(UsuarioResponse::from).toList();
    }

    @Override
    @Transactional
    @Auditable(accion = "CAMBIAR_ESTADO", entidad = ENTIDAD)
    public UsuarioResponse cambiarEstado(Long id, boolean activo) {
        if (!activo && id.equals(currentUserProvider.actual().id())) {
            throw new BusinessRuleException("No puede desactivar su propio usuario");
        }
        Usuario usuario = Recursos.obtener(usuarioRepository, id, ENTIDAD);
        usuario.setActivo(activo);
        return UsuarioResponse.from(usuario);
    }

    private Sucursal resolverSucursal(UsuarioRequest request) {
        if (request.sucursalId() == null) {
            if (request.rol().restringidoASucursal()) {
                throw new BusinessRuleException("El rol " + request.rol() + " requiere una sucursal asignada");
            }
            return null;
        }
        return Recursos.obtener(sucursalRepository, request.sucursalId(), "Sucursal");
    }
}
