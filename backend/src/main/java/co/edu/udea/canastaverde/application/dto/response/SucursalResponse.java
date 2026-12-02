package co.edu.udea.canastaverde.application.dto.response;

import co.edu.udea.canastaverde.domain.entity.Sucursal;

public record SucursalResponse(Long id, String nombre, String direccion, String ciudad, boolean activa) {

    public static SucursalResponse from(Sucursal sucursal) {
        return new SucursalResponse(
                sucursal.getId(),
                sucursal.getNombre(),
                sucursal.getDireccion(),
                sucursal.getCiudad(),
                sucursal.isActiva());
    }
}
