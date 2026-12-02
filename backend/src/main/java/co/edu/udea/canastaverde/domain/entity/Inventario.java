package co.edu.udea.canastaverde.domain.entity;

import co.edu.udea.canastaverde.domain.exception.BusinessRuleException;
import co.edu.udea.canastaverde.domain.exception.InsufficientStockException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "inventario")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Inventario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_inventario")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_producto")
    private Producto producto;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_sucursal")
    private Sucursal sucursal;

    @Builder.Default
    @Column(name = "stock_actual", nullable = false)
    private int stockActual = 0;

    @Builder.Default
    @Column(name = "stock_minimo", nullable = false)
    private int stockMinimo = 0;

    @Builder.Default
    @Column(name = "fecha_actualizacion", nullable = false)
    private LocalDateTime fechaActualizacion = LocalDateTime.now();

    public void descontar(int cantidad) {
        validarCantidadPositiva(cantidad);
        if (cantidad > stockActual) {
            throw new InsufficientStockException(producto.getNombre(), stockActual, cantidad);
        }
        stockActual -= cantidad;
        fechaActualizacion = LocalDateTime.now();
    }

    public void reponer(int cantidad) {
        validarCantidadPositiva(cantidad);
        stockActual += cantidad;
        fechaActualizacion = LocalDateTime.now();
    }

    public void configurarStockMinimo(int nuevoMinimo) {
        if (nuevoMinimo < 0) {
            throw new BusinessRuleException("El stock mínimo no puede ser negativo");
        }
        stockMinimo = nuevoMinimo;
        fechaActualizacion = LocalDateTime.now();
    }

    public boolean estaBajoMinimo() {
        return stockActual < stockMinimo;
    }

    public boolean estaAgotado() {
        return stockActual == 0;
    }

    public int cantidadSugeridaReposicion(int factorStockMinimo) {
        return Math.max(stockMinimo * factorStockMinimo - stockActual, 1);
    }

    private void validarCantidadPositiva(int cantidad) {
        if (cantidad <= 0) {
            throw new BusinessRuleException("La cantidad debe ser mayor que cero");
        }
    }
}
