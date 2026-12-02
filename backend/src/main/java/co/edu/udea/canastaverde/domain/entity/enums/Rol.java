package co.edu.udea.canastaverde.domain.entity.enums;

public enum Rol {
    GERENTE,
    ADMIN_SUCURSAL,
    CAJERO,
    COMPRADOR;

    public boolean restringidoASucursal() {
        return this == ADMIN_SUCURSAL || this == CAJERO;
    }

    public String authority() {
        return "ROLE_" + name();
    }
}
