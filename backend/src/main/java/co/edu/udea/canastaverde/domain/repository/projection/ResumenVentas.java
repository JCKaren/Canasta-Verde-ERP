package co.edu.udea.canastaverde.domain.repository.projection;

import java.math.BigDecimal;

public record ResumenVentas(BigDecimal ventas, BigDecimal costo, Long numeroVentas) {
}
