package co.edu.udea.canastaverde.application.dto.response;

import co.edu.udea.canastaverde.domain.entity.Proveedor;

public record ProveedorResponse(Long id, String nit, String razonSocial, String contacto, String telefono,
                                String email, Integer tiempoEntregaDias, boolean activo) {

    public static ProveedorResponse from(Proveedor proveedor) {
        return new ProveedorResponse(
                proveedor.getId(),
                proveedor.getNit(),
                proveedor.getRazonSocial(),
                proveedor.getContacto(),
                proveedor.getTelefono(),
                proveedor.getEmail(),
                proveedor.getTiempoEntregaDias(),
                proveedor.isActivo());
    }
}
