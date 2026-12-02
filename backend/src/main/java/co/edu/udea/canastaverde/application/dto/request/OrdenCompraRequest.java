package co.edu.udea.canastaverde.application.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

public record OrdenCompraRequest(
        @NotNull(message = "El proveedor es obligatorio")
        Long proveedorId,

        @NotNull(message = "La sucursal es obligatoria")
        Long sucursalId,

        @FutureOrPresent(message = "La fecha esperada no puede estar en el pasado")
        LocalDate fechaEsperada,

        @NotEmpty(message = "La orden debe tener al menos un producto")
        @Size(max = 100, message = "La orden admite máximo 100 líneas")
        List<@Valid @NotNull ItemRequest> items) {
}
