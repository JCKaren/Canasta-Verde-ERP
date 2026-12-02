package co.edu.udea.canastaverde.domain.repository.projection;

import java.math.BigDecimal;
import java.time.LocalDate;

public record VentaDiaria(LocalDate fecha, BigDecimal total) {
}
