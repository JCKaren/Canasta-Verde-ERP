package co.edu.udea.canastaverde.application.dto.request;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;
import java.time.LocalDate;

public record OrdenDesdeAlertaRequest(
        @Positive(message = "La cantidad debe ser mayor que cero")
        @Max(value = 10000, message = "La cantidad no puede superar 10000 unidades")
        Integer cantidad,

        @FutureOrPresent(message = "La fecha esperada no puede estar en el pasado")
        LocalDate fechaEsperada) {
}
