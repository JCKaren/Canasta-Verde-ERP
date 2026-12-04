package co.edu.udea.canastaverde.infrastructure.controller;

import co.edu.udea.canastaverde.application.dto.request.AnalisisComercialRequest;
import co.edu.udea.canastaverde.application.dto.request.AnalisisInventarioRequest;
import co.edu.udea.canastaverde.application.dto.request.OrdenesBorradorRequest;
import co.edu.udea.canastaverde.application.dto.response.AnalisisComercialResponse;
import co.edu.udea.canastaverde.application.dto.response.AnalisisInventarioResponse;
import co.edu.udea.canastaverde.application.dto.response.OrdenCompraResponse;
import co.edu.udea.canastaverde.application.ia.agente.AgenteComercial;
import co.edu.udea.canastaverde.application.ia.agente.AgenteInventario;
import co.edu.udea.canastaverde.domain.security.Permisos;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/agentes")
@RequiredArgsConstructor
public class AgenteController {

    private final AgenteInventario agenteInventario;
    private final AgenteComercial agenteComercial;

    /** Agente 1: prioriza la reposición usando la tendencia que le entrega el agente comercial. */
    @PostMapping("/inventario")
    @PreAuthorize(Permisos.AGENTE_INVENTARIO)
    public AnalisisInventarioResponse analizarInventario(@RequestBody(required = false) AnalisisInventarioRequest request) {
        return agenteInventario.analizar(request);
    }

    /** Convierte recomendaciones del agente de inventario en órdenes de compra PENDIENTES (aprobación humana). */
    @PostMapping("/inventario/ordenes-borrador")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(Permisos.AGENTE_INVENTARIO)
    public List<OrdenCompraResponse> crearBorradores(@Valid @RequestBody OrdenesBorradorRequest request) {
        return agenteInventario.crearBorradores(request);
    }

    /** Agente 2: analiza ventas, tendencias y sugiere acciones comerciales. */
    @PostMapping("/comercial")
    @PreAuthorize(Permisos.ASISTENTE_IA)
    public AnalisisComercialResponse analizarComercial(@RequestBody(required = false) AnalisisComercialRequest request) {
        return agenteComercial.analizar(request);
    }
}
