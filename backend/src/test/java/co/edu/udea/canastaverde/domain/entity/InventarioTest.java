package co.edu.udea.canastaverde.domain.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;
import co.edu.udea.canastaverde.domain.exception.BusinessRuleException;
import co.edu.udea.canastaverde.domain.exception.InsufficientStockException;
import org.junit.jupiter.api.Test;

class InventarioTest {

    private static final LocalDateTime MOMENTO = LocalDateTime.of(2026, 12, 1, 10, 0);

    private Inventario inventario(int stock, int minimo) {
        return Inventario.builder()
                .producto(Producto.builder().nombre("Leche entera 1 L").build())
                .stockActual(stock)
                .stockMinimo(minimo)
                .build();
    }

    @Test
    void descontarReduceElStockYDetectaBajoMinimo() {
        Inventario inventario = inventario(12, 10);

        inventario.descontar(5, MOMENTO);

        assertThat(inventario.getStockActual()).isEqualTo(7);
        assertThat(inventario.estaBajoMinimo()).isTrue();
        assertThat(inventario.estaAgotado()).isFalse();
    }

    @Test
    void descontarMasDeLoDisponibleLanzaExcepcionSinModificarStock() {
        Inventario inventario = inventario(3, 1);

        assertThatThrownBy(() -> inventario.descontar(4, MOMENTO))
                .isInstanceOf(InsufficientStockException.class)
                .hasMessageContaining("disponible 3, solicitado 4");
        assertThat(inventario.getStockActual()).isEqualTo(3);
    }

    @Test
    void cantidadesNoPositivasSonRechazadas() {
        Inventario inventario = inventario(10, 2);

        assertThatThrownBy(() -> inventario.reponer(0, MOMENTO)).isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> inventario.descontar(-1, MOMENTO)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void cantidadSugeridaCubreElDobleDelMinimo() {
        assertThat(inventario(4, 10).cantidadSugeridaReposicion(2)).isEqualTo(16);
        assertThat(inventario(40, 10).cantidadSugeridaReposicion(2)).isEqualTo(1);
    }
}
