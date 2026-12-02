package co.edu.udea.canastaverde.application.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ClienteRequest(
        @NotBlank(message = "El documento es obligatorio")
        @Pattern(regexp = "^\\d{5,20}$", message = "El documento debe tener entre 5 y 20 dígitos")
        String documento,

        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 150)
        String nombre,

        @Pattern(regexp = "^\\+?\\d{7,15}$", message = "El teléfono debe tener entre 7 y 15 dígitos")
        String telefono,

        @Email(message = "El correo no tiene un formato válido")
        @Size(max = 120)
        String email) {
}
