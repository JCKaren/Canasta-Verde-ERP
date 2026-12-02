package co.edu.udea.canastaverde.application.service;

import co.edu.udea.canastaverde.application.dto.request.CategoriaRequest;
import co.edu.udea.canastaverde.application.dto.response.CategoriaResponse;
import java.util.List;

public interface CategoriaService {

    CategoriaResponse crear(CategoriaRequest request);

    CategoriaResponse actualizar(Long id, CategoriaRequest request);

    CategoriaResponse obtener(Long id);

    List<CategoriaResponse> listar();

    void eliminar(Long id);
}
