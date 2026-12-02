package co.edu.udea.canastaverde.application.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record ProveedorRequest(
        @NotBlank(message = "El NIT es obligatorio")
        @Pattern(regexp = "^\\d{6,12}-\\d$", message = "El NIT debe tener el formato 900123456-7")
        String nit,

        @NotBlank(message = "La razón social es obligatoria")
        @Size(max = 150)
        String razonSocial,

        @Size(max = 100)
        String contacto,

        @Pattern(regexp = "^\\+?\\d{7,15}$", message = "El teléfono debe tener entre 7 y 15 dígitos")
        String telefono,

        @Email(message = "El correo no tiene un formato válido")
        @Size(max = 120)
        String email,

        @NotNull(message = "El tiempo de entrega es obligatorio")
        @Positive(message = "El tiempo de entrega debe ser mayor que cero")
        @Max(value = 60, message = "El tiempo de entrega no puede superar 60 días")
        Integer tiempoEntregaDias) {
}
