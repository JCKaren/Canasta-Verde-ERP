package co.edu.udea.canastaverde.application.service;

import co.edu.udea.canastaverde.application.dto.request.UsuarioRequest;
import co.edu.udea.canastaverde.application.dto.response.UsuarioResponse;
import java.util.List;

public interface UsuarioService {

    UsuarioResponse crear(UsuarioRequest request);

    List<UsuarioResponse> listar();

    UsuarioResponse cambiarEstado(Long id, boolean activo);
}
