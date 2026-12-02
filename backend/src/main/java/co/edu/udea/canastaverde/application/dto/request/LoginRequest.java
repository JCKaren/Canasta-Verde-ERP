package co.edu.udea.canastaverde.application.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "El correo no tiene un formato válido")
        @Size(max = 120)
        String email,

        @NotBlank(message = "La contraseña es obligatoria")
        @Size(max = 72)
        String password) {
}
