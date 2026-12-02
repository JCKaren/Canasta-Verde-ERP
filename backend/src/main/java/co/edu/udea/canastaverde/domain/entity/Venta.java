package co.edu.udea.canastaverde.domain.entity;

import co.edu.udea.canastaverde.domain.entity.enums.EstadoVenta;
import co.edu.udea.canastaverde.domain.exception.BusinessRuleException;
import co.edu.udea.canastaverde.domain.exception.InvalidStateTransitionException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "venta")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Venta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_venta")
    private Long id;

    @Column(nullable = false)
    private LocalDateTime fecha;

    @Builder.Default
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal total = BigDecimal.ZERO;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoVenta estado = EstadoVenta.CONFIRMADA;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_cliente")
    private Cliente cliente;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_sucursal")
    private Sucursal sucursal;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_usuario")
    private Usuario usuario;

    @Builder.Default
    @OneToMany(mappedBy = "venta", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DetalleVenta> detalles = new ArrayList<>();

    public void agregarDetalle(Producto producto, int cantidad) {
        if (cantidad <= 0) {
            throw new BusinessRuleException("La cantidad debe ser mayor que cero");
        }
        DetalleVenta detalle = DetalleVenta.builder()
                .venta(this)
                .producto(producto)
                .cantidad(cantidad)
                .precioUnitario(producto.getPrecioVenta())
                .costoUnitario(producto.getCostoUnitario())
                .build();
        detalle.setSubtotal(detalle.calcularSubtotal());
        detalles.add(detalle);
        total = calcularTotal();
    }

    public BigDecimal calcularTotal() {
        return detalles.stream()
                .map(DetalleVenta::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public void confirmar() {
        if (detalles.isEmpty()) {
            throw new BusinessRuleException("La venta debe tener al menos un producto");
        }
        estado = EstadoVenta.CONFIRMADA;
        total = calcularTotal();
    }

    public void anular() {
        if (estado != EstadoVenta.CONFIRMADA) {
            throw new InvalidStateTransitionException("La venta", estado, EstadoVenta.ANULADA);
        }
        estado = EstadoVenta.ANULADA;
    }
}
