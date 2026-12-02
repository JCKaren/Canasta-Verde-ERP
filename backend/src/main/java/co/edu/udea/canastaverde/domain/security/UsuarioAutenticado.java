package co.edu.udea.canastaverde.domain.security;

import co.edu.udea.canastaverde.domain.entity.enums.Rol;

public record UsuarioAutenticado(Long id, String email, String nombre, Rol rol, Long sucursalId) {

    public boolean restringidoASucursal() {
        return rol.restringidoASucursal();
    }
}
