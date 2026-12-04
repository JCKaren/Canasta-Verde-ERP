package co.edu.udea.canastaverde.domain.entity;

import co.edu.udea.canastaverde.domain.entity.enums.EstadoAlerta;
import co.edu.udea.canastaverde.domain.exception.BusinessRuleException;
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
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "alerta_stock")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AlertaStock {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_alerta")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_inventario")
    private Inventario inventario;

    @Column(nullable = false)
    private LocalDateTime fecha;

    @Column(name = "stock_registrado", nullable = false)
    private int stockRegistrado;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoAlerta estado = EstadoAlerta.ABIERTA;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_orden")
    private OrdenCompra ordenCompra;

    public static AlertaStock generarPara(Inventario inventario, LocalDateTime fecha) {
        return AlertaStock.builder()
                .inventario(inventario)
                .fecha(fecha)
                .stockRegistrado(inventario.getStockActual())
                .build();
    }

    public void atender(OrdenCompra orden) {
        if (estado != EstadoAlerta.ABIERTA) {
            throw new BusinessRuleException("La alerta %d ya fue atendida".formatted(id));
        }
        estado = EstadoAlerta.ATENDIDA;
        ordenCompra = orden;
    }
}
