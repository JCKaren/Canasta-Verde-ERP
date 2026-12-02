package co.edu.udea.canastaverde.infrastructure.controller;

import co.edu.udea.canastaverde.application.dto.request.OrdenDesdeAlertaRequest;
import co.edu.udea.canastaverde.application.dto.response.AlertaStockResponse;
import co.edu.udea.canastaverde.application.dto.response.OrdenCompraResponse;
import co.edu.udea.canastaverde.application.service.AlertaStockService;
import co.edu.udea.canastaverde.application.service.OrdenCompraService;
import co.edu.udea.canastaverde.domain.entity.enums.EstadoAlerta;
import co.edu.udea.canastaverde.domain.security.Permisos;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/alertas")
@RequiredArgsConstructor
@PreAuthorize(Permisos.ABASTECIMIENTO)
public class AlertaStockController {

    private final AlertaStockService alertaStockService;
    private final OrdenCompraService ordenCompraService;

    @GetMapping
    public List<AlertaStockResponse> buscar(@RequestParam(required = false) EstadoAlerta estado, @RequestParam(required = false) Long sucursalId) {
        return alertaStockService.buscar(estado, sucursalId);
    }

    @PostMapping("/{id}/orden-compra")
    @ResponseStatus(HttpStatus.CREATED)
    public OrdenCompraResponse generarOrden(@PathVariable Long id, @Valid @RequestBody(required = false) OrdenDesdeAlertaRequest request) {
        return ordenCompraService.crearDesdeAlerta(id, request);
    }
}
