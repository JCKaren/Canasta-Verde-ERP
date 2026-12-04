package co.edu.udea.canastaverde.domain.entity;

import co.edu.udea.canastaverde.domain.exception.BusinessRuleException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "producto")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Producto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_producto")
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String codigo;

    @Column(nullable = false, length = 150)
    private String nombre;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_categoria")
    private Categoria categoria;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_proveedor")
    private Proveedor proveedor;

    @Column(name = "costo_unitario", nullable = false, precision = 14, scale = 2)
    private BigDecimal costoUnitario;

    @Column(name = "precio_venta", nullable = false, precision = 14, scale = 2)
    private BigDecimal precioVenta;

    /** URL o data URL de la imagen del producto (opcional). */
    @Column(name = "imagen_url", columnDefinition = "TEXT")
    private String imagenUrl;

    @Builder.Default
    @Column(nullable = false)
    private boolean activo = true;

    public BigDecimal calcularMargenUnitario() {
        return precioVenta.subtract(costoUnitario);
    }

    public void validarPrecio() {
        if (precioVenta.compareTo(costoUnitario) < 0) {
            throw new BusinessRuleException("El precio de venta no puede ser menor que el costo unitario");
        }
    }
}
