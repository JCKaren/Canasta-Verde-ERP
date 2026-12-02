package co.edu.udea.canastaverde.application.dto.response;

import co.edu.udea.canastaverde.domain.entity.Sucursal;
import co.edu.udea.canastaverde.domain.entity.Usuario;
import co.edu.udea.canastaverde.domain.entity.enums.Rol;
import java.util.Optional;

public record UsuarioResponse(Long id, String nombre, String email, Rol rol, Long sucursalId, String sucursal,
                              boolean activo) {

    public static UsuarioResponse from(Usuario usuario) {
        Optional<Sucursal> sucursal = Optional.ofNullable(usuario.getSucursal());
        return new UsuarioResponse(
                usuario.getId(),
                usuario.getNombre(),
                usuario.getEmail(),
                usuario.getRol(),
                sucursal.map(Sucursal::getId).orElse(null),
                sucursal.map(Sucursal::getNombre).orElse(null),
                usuario.isActivo());
    }
}
