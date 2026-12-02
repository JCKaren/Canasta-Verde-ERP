package co.edu.udea.canastaverde.application.service;

import co.edu.udea.canastaverde.application.dto.response.BitacoraResponse;
import co.edu.udea.canastaverde.application.dto.response.PaginaResponse;
import co.edu.udea.canastaverde.domain.entity.enums.ResultadoRegistro;
import co.edu.udea.canastaverde.domain.entity.enums.TipoRegistro;
import java.time.LocalDate;
import org.springframework.data.domain.Pageable;

public interface BitacoraService {

    void registrar(TipoRegistro tipo, String accion, String entidad, String detalle, ResultadoRegistro resultado);

    void registrarComo(String usuario, TipoRegistro tipo, String accion, String entidad, String detalle,
                       ResultadoRegistro resultado);

    PaginaResponse<BitacoraResponse> buscar(TipoRegistro tipo, String usuario, String entidad, LocalDate desde,
                                            LocalDate hasta, Pageable pageable);
}
