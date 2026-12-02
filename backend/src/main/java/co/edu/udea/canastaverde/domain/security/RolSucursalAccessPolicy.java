package co.edu.udea.canastaverde.domain.security;

import co.edu.udea.canastaverde.domain.exception.BranchAccessDeniedException;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RolSucursalAccessPolicy implements SucursalAccessPolicy {

    private final CurrentUserProvider currentUserProvider;

    @Override
    public void validar(Long sucursalId) {
        UsuarioAutenticado usuario = currentUserProvider.actual();
        if (usuario.restringidoASucursal() && !Objects.equals(usuario.sucursalId(), sucursalId)) {
            throw new BranchAccessDeniedException(sucursalId);
        }
    }

    @Override
    public Long resolverFiltro(Long sucursalSolicitada) {
        UsuarioAutenticado usuario = currentUserProvider.actual();
        if (!usuario.restringidoASucursal()) {
            return sucursalSolicitada;
        }
        if (sucursalSolicitada != null && !sucursalSolicitada.equals(usuario.sucursalId())) {
            throw new BranchAccessDeniedException(sucursalSolicitada);
        }
        return usuario.sucursalId();
    }
}
