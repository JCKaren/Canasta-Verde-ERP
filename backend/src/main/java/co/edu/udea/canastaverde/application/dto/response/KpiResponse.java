package co.edu.udea.canastaverde.application.dto.response;

import java.math.BigDecimal;
import java.util.Map;

public record KpiResponse(String codigo, String nombre, String definicion, String formula, String periodo,
                          String fuente, String unidad, BigDecimal valor, String meta, Boolean cumpleMeta,
                          String interpretacion, Map<String, Object> detalle) {
}
