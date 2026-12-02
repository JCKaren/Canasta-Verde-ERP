package co.edu.udea.canastaverde.application.service;

import co.edu.udea.canastaverde.application.dto.request.ProductoRequest;
import co.edu.udea.canastaverde.application.dto.response.ProductoResponse;
import java.util.List;

public interface ProductoService {

    ProductoResponse crear(ProductoRequest request);

    ProductoResponse actualizar(Long id, ProductoRequest request);

    ProductoResponse obtener(Long id);

    List<ProductoResponse> buscar(Long categoriaId, Long proveedorId, Boolean activo, String texto);

    ProductoResponse cambiarEstado(Long id, boolean activo);
}
