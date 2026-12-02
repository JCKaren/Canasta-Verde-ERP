package co.edu.udea.canastaverde.application.dto.request;

import jakarta.validation.constraints.PastOrPresent;
import java.time.LocalDate;

public record RecepcionOrdenRequest(
        @PastOrPresent(message = "La fecha de recepción no puede estar en el futuro")
        LocalDate fechaRecepcion) {
}
