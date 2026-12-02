package co.edu.udea.canastaverde.application.dto.response;

import co.edu.udea.canastaverde.domain.entity.Cliente;
import java.time.LocalDate;

public record ClienteResponse(Long id, String documento, String nombre, String telefono, String email,
                              LocalDate fechaRegistro) {

    public static ClienteResponse from(Cliente cliente) {
        return new ClienteResponse(
                cliente.getId(),
                cliente.getDocumento(),
                cliente.getNombre(),
                cliente.getTelefono(),
                cliente.getEmail(),
                cliente.getFechaRegistro());
    }
}
