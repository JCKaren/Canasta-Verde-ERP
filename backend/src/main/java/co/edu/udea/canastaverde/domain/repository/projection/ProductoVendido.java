package co.edu.udea.canastaverde.domain.repository.projection;

import java.math.BigDecimal;

public record ProductoVendido(Long id, String codigo, String nombre, Long unidades, BigDecimal total) {
}
