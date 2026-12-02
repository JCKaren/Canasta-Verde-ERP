package co.edu.udea.canastaverde.domain.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.edu.udea.canastaverde.domain.entity.enums.EstadoOrden;
import co.edu.udea.canastaverde.domain.entity.enums.OrigenOrden;
import co.edu.udea.canastaverde.domain.exception.BusinessRuleException;
import co.edu.udea.canastaverde.domain.exception.InvalidStateTransitionException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class OrdenCompraTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 1);

    private final Proveedor proveedor = Proveedor.builder().id(1L).razonSocial("Lácteos").build();

    private OrdenCompra orden() {
        return OrdenCompra.builder()
                .proveedor(proveedor)
                .fechaCreacion(HOY.atStartOfDay())
                .fechaEsperada(HOY.plusDays(2))
                .origen(OrigenOrden.MANUAL)
                .build();
    }

    private Producto producto(Proveedor suministrador) {
        return Producto.builder()
                .id(10L)
                .nombre("Queso")
                .proveedor(suministrador)
                .costoUnitario(new BigDecimal("9800"))
                .build();
    }

    @Test
    void flujoCompletoPendienteAprobadaRecibidaATiempo() {
        OrdenCompra orden = orden();
        orden.agregarDetalle(producto(proveedor), 3);

        orden.aprobar(Usuario.builder().id(2L).build());
        orden.recibir(HOY.plusDays(2));

        assertThat(orden.getEstado()).isEqualTo(EstadoOrden.RECIBIDA);
        assertThat(orden.getTotal()).isEqualByComparingTo("29400");
        assertThat(orden.entregadaATiempo()).isTrue();
    }

    @Test
    void recibirSinAprobarEsUnaTransicionInvalida() {
        OrdenCompra orden = orden();

        assertThatThrownBy(() -> orden.recibir(HOY))
                .isInstanceOf(InvalidStateTransitionException.class)
                .hasMessageContaining("PENDIENTE a RECIBIDA");
    }

    @Test
    void unaOrdenRecibidaNoSePuedeCancelar() {
        OrdenCompra orden = orden();
        orden.aprobar(Usuario.builder().id(2L).build());
        orden.recibir(HOY.plusDays(5));

        assertThat(orden.entregadaATiempo()).isFalse();
        assertThatThrownBy(orden::cancelar).isInstanceOf(InvalidStateTransitionException.class);
    }

    @Test
    void rechazaProductosDeOtroProveedor() {
        OrdenCompra orden = orden();
        Proveedor otro = Proveedor.builder().id(99L).build();

        assertThatThrownBy(() -> orden.agregarDetalle(producto(otro), 1))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void rechazaFechaDeRecepcionAnteriorALaCreacion() {
        OrdenCompra orden = orden();
        orden.setFechaCreacion(LocalDateTime.of(2026, 12, 1, 9, 0));
        orden.aprobar(Usuario.builder().id(2L).build());

        assertThatThrownBy(() -> orden.recibir(HOY.minusDays(1))).isInstanceOf(BusinessRuleException.class);
    }
}
