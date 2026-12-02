package co.edu.udea.canastaverde.application.service;

import co.edu.udea.canastaverde.application.dto.request.VentaRequest;
import co.edu.udea.canastaverde.application.dto.response.PaginaResponse;
import co.edu.udea.canastaverde.application.dto.response.VentaResponse;
import co.edu.udea.canastaverde.domain.entity.enums.EstadoVenta;
import java.time.LocalDate;
import org.springframework.data.domain.Pageable;

public interface VentaService {

    VentaResponse registrar(VentaRequest request);

    VentaResponse obtener(Long id);

    PaginaResponse<VentaResponse> buscar(Long sucursalId, Long clienteId, EstadoVenta estado, LocalDate desde,
                                         LocalDate hasta, Pageable pageable);

    VentaResponse anular(Long id);
}
