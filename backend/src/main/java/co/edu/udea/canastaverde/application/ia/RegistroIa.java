package co.edu.udea.canastaverde.application.ia;

import co.edu.udea.canastaverde.application.service.BitacoraService;
import co.edu.udea.canastaverde.domain.config.BusinessProperties;
import co.edu.udea.canastaverde.domain.entity.enums.ResultadoRegistro;
import co.edu.udea.canastaverde.domain.entity.enums.TipoRegistro;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Registra en la bitácora (tipo AGENTE) cada ejecución del chatbot y de los agentes (RF-24, RNF-07).
 * Se consulta con {@code GET /api/bitacora?tipo=AGENTE}.
 */
@Component
@RequiredArgsConstructor
public class RegistroIa {

    private final BitacoraService bitacoraService;
    private final BusinessProperties properties;

    public void exito(String accion, String origen, String detalle) {
        registrar(accion, origen, detalle, ResultadoRegistro.EXITO);
    }

    public void fallo(String accion, String origen, String detalle) {
        registrar(accion, origen, detalle, ResultadoRegistro.FALLO);
    }

    private void registrar(String accion, String origen, String detalle, ResultadoRegistro resultado) {
        bitacoraService.registrar(TipoRegistro.AGENTE, accion, origen, recortar(detalle), resultado);
    }

    private String recortar(String texto) {
        if (texto == null) {
            return "";
        }
        int maximo = properties.auditoria().longitudMaximaDetalle();
        return texto.length() > maximo ? texto.substring(0, maximo) : texto;
    }
}
