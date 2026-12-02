package co.edu.udea.canastaverde.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

@Entity
@Immutable
@Table(name = "v_venta_confirmada")
@Getter
@NoArgsConstructor
public class VentaConfirmada {

    @Id
    @Column(name = "id_detalle")
    private Long id;

    @Column(name = "id_venta")
    private Long ventaId;

    private LocalDateTime fecha;

    @Column(name = "id_cliente")
    private Long clienteId;

    @Column(name = "id_sucursal")
    private Long sucursalId;

    private String sucursal;

    @Column(name = "id_categoria")
    private Long categoriaId;

    private String categoria;

    @Column(name = "id_producto")
    private Long productoId;

    private String codigo;

    private String producto;

    private int cantidad;

    private BigDecimal subtotal;

    private BigDecimal costo;
}
