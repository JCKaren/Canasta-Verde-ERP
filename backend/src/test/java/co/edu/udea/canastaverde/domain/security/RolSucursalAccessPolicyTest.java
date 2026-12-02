package co.edu.udea.canastaverde.domain.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import co.edu.udea.canastaverde.domain.entity.enums.Rol;
import co.edu.udea.canastaverde.domain.exception.BranchAccessDeniedException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RolSucursalAccessPolicyTest {

    @Mock
    private CurrentUserProvider currentUserProvider;

    @InjectMocks
    private RolSucursalAccessPolicy policy;

    private void autenticar(Rol rol, Long sucursalId) {
        when(currentUserProvider.actual()).thenReturn(new UsuarioAutenticado(1L, "u@test", "U", rol, sucursalId));
    }

    @Test
    void cajeroNoPuedeOperarEnOtraSucursal() {
        autenticar(Rol.CAJERO, 1L);

        assertThatThrownBy(() -> policy.validar(2L)).isInstanceOf(BranchAccessDeniedException.class);
    }

    @Test
    void gerentePuedeOperarEnCualquierSucursal() {
        autenticar(Rol.GERENTE, null);

        assertThatCode(() -> policy.validar(3L)).doesNotThrowAnyException();
        assertThat(policy.resolverFiltro(null)).isNull();
    }

    @Test
    void administradorQuedaFiltradoASuSucursal() {
        autenticar(Rol.ADMIN_SUCURSAL, 4L);

        assertThat(policy.resolverFiltro(null)).isEqualTo(4L);
    }
}
