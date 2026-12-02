package co.edu.udea.canastaverde.application.dto.response;

import co.edu.udea.canastaverde.domain.entity.Bitacora;
import co.edu.udea.canastaverde.domain.entity.enums.ResultadoRegistro;
import co.edu.udea.canastaverde.domain.entity.enums.TipoRegistro;
import java.time.LocalDateTime;

public record BitacoraResponse(Long id, LocalDateTime fecha, TipoRegistro tipo, String usuario, String accion,
                               String entidad, String detalle, ResultadoRegistro resultado) {

    public static BitacoraResponse from(Bitacora bitacora) {
        return new BitacoraResponse(
                bitacora.getId(),
                bitacora.getFecha(),
                bitacora.getTipo(),
                bitacora.getUsuario(),
                bitacora.getAccion(),
                bitacora.getEntidad(),
                bitacora.getDetalle(),
                bitacora.getResultado());
    }
}
