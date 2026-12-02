package co.edu.udea.canastaverde.infrastructure.handler;

import java.time.LocalDateTime;
import java.util.List;

public record ErrorResponse(LocalDateTime fecha, int estado, String codigo, String mensaje, String ruta,
                            List<CampoError> errores) {

    public record CampoError(String campo, String mensaje) {
    }
}
