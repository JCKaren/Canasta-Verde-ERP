package co.edu.udea.canastaverde.application.service;

import co.edu.udea.canastaverde.application.dto.request.ProveedorRequest;
import co.edu.udea.canastaverde.application.dto.response.ProveedorResponse;
import java.util.List;

public interface ProveedorService {

    ProveedorResponse crear(ProveedorRequest request);

    ProveedorResponse actualizar(Long id, ProveedorRequest request);

    ProveedorResponse obtener(Long id);

    List<ProveedorResponse> buscar(Boolean activo, String texto);

    ProveedorResponse cambiarEstado(Long id, boolean activo);
}
