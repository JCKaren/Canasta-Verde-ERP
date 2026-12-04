package co.edu.udea.canastaverde.application.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record ProductoRequest(
        @NotBlank(message = "El código es obligatorio")
        @Pattern(regexp = "^[A-Za-z0-9-]{3,30}$", message = "El código solo admite letras, números y guiones (3 a 30)")
        String codigo,

        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 150)
        String nombre,

        @NotNull(message = "La categoría es obligatoria")
        Long categoriaId,

        @NotNull(message = "El proveedor es obligatorio")
        Long proveedorId,

        @NotNull(message = "El costo unitario es obligatorio")
        @DecimalMin(value = "0.01", message = "El costo unitario debe ser mayor que cero")
        @Digits(integer = 12, fraction = 2)
        BigDecimal costoUnitario,

        @NotNull(message = "El precio de venta es obligatorio")
        @DecimalMin(value = "0.01", message = "El precio de venta debe ser mayor que cero")
        @Digits(integer = 12, fraction = 2)
        BigDecimal precioVenta,

        /* Opcional: https://..., /productos/archivo.jpg o data:image/(png|jpeg|webp);base64,... (máx. ~700 KB). */
        @Size(max = 1_000_000, message = "La imagen es demasiado grande (máximo 700 KB)")
        @Pattern(regexp = "^(https?://[^\\s]+|/[^\\s]+|data:image/(png|jpeg|webp);base64,[A-Za-z0-9+/=]+)$",
                message = "La imagen debe ser una URL válida o un archivo PNG, JPG o WEBP")
        String imagenUrl) {
}
