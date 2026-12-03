package co.edu.udea.canastaverde.application.dto.response;

import java.math.BigDecimal;

/**
 * Comparación de unidades vendidas de un producto entre el periodo analizado y el periodo anterior de igual duración.
 */
public record TendenciaProducto(Long productoId, String codigo, String producto, long unidades,
                                long unidadesAnterior, BigDecimal ventas, BigDecimal variacionPorcentaje,
                                Tendencia tendencia) {

    public enum Tendencia {
        /** Variación mayor o igual al umbral positivo. */
        CRECIENTE,
        /** Variación dentro del umbral. */
        ESTABLE,
        /** Variación menor o igual al umbral negativo. */
        DECRECIENTE,
        /** No tuvo ventas en el periodo anterior y sí en el actual. */
        NUEVO,
        /** Vendió en el periodo anterior pero no en el actual. */
        SIN_VENTAS
    }
}
