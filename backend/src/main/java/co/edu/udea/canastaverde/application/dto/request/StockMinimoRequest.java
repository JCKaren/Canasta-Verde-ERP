package co.edu.udea.canastaverde.application.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record StockMinimoRequest(
        @NotNull(message = "El stock mínimo es obligatorio")
        @PositiveOrZero(message = "El stock mínimo no puede ser negativo")
        @Max(value = 100000, message = "El stock mínimo no puede superar 100000 unidades")
        Integer stockMinimo) {
}
