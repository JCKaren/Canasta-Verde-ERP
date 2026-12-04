package co.edu.udea.canastaverde.application.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Recomendaciones del agente de inventario que el usuario eligió convertir en órdenes de compra (RF-17).
 * Las órdenes se crean en estado PENDIENTE: un humano debe aprobarlas.
 */
public record OrdenesBorradorRequest(
        @NotEmpty(message = "Seleccione al menos una recomendación")
        @Size(max = 50, message = "Se admiten máximo 50 recomendaciones por solicitud")
        List<@Valid @NotNull ItemBorrador> items) {

    public record ItemBorrador(
            @NotNull(message = "El producto es obligatorio")
            Long productoId,

            @NotNull(message = "La sucursal es obligatoria")
            Long sucursalId,

            @NotNull(message = "La cantidad es obligatoria")
            @Positive(message = "La cantidad debe ser mayor que cero")
            @Max(value = 10000, message = "La cantidad no puede superar 10000 unidades")
            Integer cantidad) {
    }
}
