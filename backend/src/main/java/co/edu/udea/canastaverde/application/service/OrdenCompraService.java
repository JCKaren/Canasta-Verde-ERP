package co.edu.udea.canastaverde.application.service;

import co.edu.udea.canastaverde.application.dto.request.OrdenCompraRequest;
import co.edu.udea.canastaverde.application.dto.request.OrdenDesdeAlertaRequest;
import co.edu.udea.canastaverde.application.dto.request.RecepcionOrdenRequest;
import co.edu.udea.canastaverde.application.dto.response.OrdenCompraResponse;
import co.edu.udea.canastaverde.application.dto.response.PaginaResponse;
import co.edu.udea.canastaverde.domain.entity.enums.EstadoOrden;
import org.springframework.data.domain.Pageable;

public interface OrdenCompraService {

    OrdenCompraResponse crear(OrdenCompraRequest request);

    /**
     * Crea una orden en estado PENDIENTE con origen AGENTE a partir de una recomendación del agente de inventario.
     * La orden requiere aprobación humana como cualquier otra (RF-17).
     */
    OrdenCompraResponse crearDesdeAgente(OrdenCompraRequest request);

    OrdenCompraResponse crearDesdeAlerta(Long alertaId, OrdenDesdeAlertaRequest request);

    OrdenCompraResponse aprobar(Long id);

    OrdenCompraResponse recibir(Long id, RecepcionOrdenRequest request);

    OrdenCompraResponse cancelar(Long id);

    OrdenCompraResponse obtener(Long id);

    PaginaResponse<OrdenCompraResponse> buscar(EstadoOrden estado, Long proveedorId, Long sucursalId,
                                               Pageable pageable);
}
