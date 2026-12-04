package co.edu.udea.canastaverde.application.dto.response;

import co.edu.udea.canastaverde.application.dto.response.TendenciaProducto.Tendencia;
import java.math.BigDecimal;

/**
 * Recomendación de reposición del agente de inventario. El puntaje (0-100) combina el nivel de stock y la
 * tendencia de ventas que entrega el agente comercial.
 */
public record RecomendacionReposicion(Long inventarioId,
                                      Long productoId,
                                      String codigo,
                                      String producto,
                                      Long sucursalId,
                                      String sucursal,
                                      Long proveedorId,
                                      String proveedor,
                                      int stockActual,
                                      int stockMinimo,
                                      int cantidadSugerida,
                                      Tendencia tendenciaVentas,
                                      BigDecimal variacionVentasPorcentaje,
                                      int puntaje,
                                      Prioridad prioridad,
                                      String motivo) {

    public enum Prioridad {
        ALTA, MEDIA, BAJA
    }
}
