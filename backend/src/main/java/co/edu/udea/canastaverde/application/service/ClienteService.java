package co.edu.udea.canastaverde.application.service;

import co.edu.udea.canastaverde.application.dto.request.ClienteRequest;
import co.edu.udea.canastaverde.application.dto.response.ClienteResponse;
import co.edu.udea.canastaverde.application.dto.response.PaginaResponse;
import org.springframework.data.domain.Pageable;

public interface ClienteService {

    ClienteResponse crear(ClienteRequest request);

    ClienteResponse actualizar(Long id, ClienteRequest request);

    ClienteResponse obtener(Long id);

    PaginaResponse<ClienteResponse> buscar(String texto, Pageable pageable);
}
