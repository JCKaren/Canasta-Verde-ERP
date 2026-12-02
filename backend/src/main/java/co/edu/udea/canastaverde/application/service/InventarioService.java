package co.edu.udea.canastaverde.application.service;

import co.edu.udea.canastaverde.application.dto.request.InventarioRequest;
import co.edu.udea.canastaverde.application.dto.request.StockMinimoRequest;
import co.edu.udea.canastaverde.application.dto.response.InventarioResponse;
import java.util.List;

public interface InventarioService {

    InventarioResponse registrar(InventarioRequest request);

    InventarioResponse obtener(Long id);

    List<InventarioResponse> buscar(Long sucursalId, Long categoriaId, boolean soloBajoMinimo, String texto);

    InventarioResponse configurarStockMinimo(Long id, StockMinimoRequest request);
}
