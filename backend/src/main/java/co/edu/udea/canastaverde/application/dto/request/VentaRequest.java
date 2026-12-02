package co.edu.udea.canastaverde.application.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record VentaRequest(
        @NotNull(message = "La sucursal es obligatoria")
        Long sucursalId,

        Long clienteId,

        @NotEmpty(message = "La venta debe tener al menos un producto")
        @Size(max = 100, message = "La venta admite máximo 100 líneas")
        List<@Valid @NotNull ItemRequest> items) {
}
