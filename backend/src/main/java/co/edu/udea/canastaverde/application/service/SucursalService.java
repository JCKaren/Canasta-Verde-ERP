package co.edu.udea.canastaverde.application.service;

import co.edu.udea.canastaverde.application.dto.request.SucursalRequest;
import co.edu.udea.canastaverde.application.dto.response.SucursalResponse;
import java.util.List;

public interface SucursalService {

    SucursalResponse crear(SucursalRequest request);

    SucursalResponse actualizar(Long id, SucursalRequest request);

    SucursalResponse obtener(Long id);

    List<SucursalResponse> listar(boolean soloActivas);

    SucursalResponse cambiarEstado(Long id, boolean activa);
}
