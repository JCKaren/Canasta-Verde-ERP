package co.edu.udea.canastaverde.application.service;

import co.edu.udea.canastaverde.application.dto.response.AlertaStockResponse;
import co.edu.udea.canastaverde.domain.entity.AlertaStock;
import co.edu.udea.canastaverde.domain.entity.Inventario;
import co.edu.udea.canastaverde.domain.entity.enums.EstadoAlerta;
import java.util.List;
import java.util.Optional;

public interface AlertaStockService {

    Optional<AlertaStock> evaluar(Inventario inventario);

    AlertaStockResponse describir(AlertaStock alerta);

    List<AlertaStockResponse> buscar(EstadoAlerta estado, Long sucursalId);
}
