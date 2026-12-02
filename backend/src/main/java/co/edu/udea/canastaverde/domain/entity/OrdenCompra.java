package co.edu.udea.canastaverde.domain.entity;

import co.edu.udea.canastaverde.domain.entity.enums.EstadoOrden;
import co.edu.udea.canastaverde.domain.entity.enums.OrigenOrden;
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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "orden_compra")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrdenCompra {

    private static final String ENTIDAD = "La orden de compra";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_orden")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_proveedor")
    private Proveedor proveedor;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_sucursal")
    private Sucursal sucursal;

    @Column(name = "fecha_creacion", nullable = false)
    private LocalDateTime fechaCreacion;

    @Column(name = "fecha_esperada", nullable = false)
    private LocalDate fechaEsperada;

    @Column(name = "fecha_recepcion")
    private LocalDate fechaRecepcion;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoOrden estado = EstadoOrden.PENDIENTE;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrigenOrden origen;

    @Builder.Default
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal total = BigDecimal.ZERO;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_usuario_creador")
    private Usuario creadaPor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_usuario_aprobador")
    private Usuario aprobadaPor;

    @Builder.Default
    @OneToMany(mappedBy = "orden", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DetalleOrden> detalles = new ArrayList<>();

    public void agregarDetalle(Producto producto, int cantidad) {
        if (!producto.getProveedor().getId().equals(proveedor.getId())) {
            throw new BusinessRuleException(
                    "El producto '%s' no es suministrado por el proveedor de la orden".formatted(producto.getNombre()));
        }
        if (cantidad <= 0) {
            throw new BusinessRuleException("La cantidad debe ser mayor que cero");
        }
        DetalleOrden detalle = DetalleOrden.builder()
                .orden(this)
                .producto(producto)
                .cantidad(cantidad)
                .costoUnitario(producto.getCostoUnitario())
                .build();
        detalle.setSubtotal(detalle.calcularSubtotal());
        detalles.add(detalle);
        total = detalles.stream().map(DetalleOrden::getSubtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public void aprobar(Usuario aprobador) {
        transitarA(EstadoOrden.APROBADA);
        aprobadaPor = aprobador;
    }

    public void recibir(LocalDate fecha) {
        if (fecha.isBefore(fechaCreacion.toLocalDate())) {
            throw new BusinessRuleException("La fecha de recepción no puede ser anterior a la creación de la orden");
        }
        transitarA(EstadoOrden.RECIBIDA);
        fechaRecepcion = fecha;
    }

    public void cancelar() {
        transitarA(EstadoOrden.CANCELADA);
    }

    public boolean entregadaATiempo() {
        return estado == EstadoOrden.RECIBIDA && !fechaRecepcion.isAfter(fechaEsperada);
    }

    private void transitarA(EstadoOrden destino) {
        if (!estado.puedeTransitarA(destino)) {
            throw new InvalidStateTransitionException(ENTIDAD, estado, destino);
        }
        estado = destino;
    }
}
