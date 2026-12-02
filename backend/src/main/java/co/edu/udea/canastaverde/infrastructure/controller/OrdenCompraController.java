package co.edu.udea.canastaverde.infrastructure.controller;

import co.edu.udea.canastaverde.application.dto.request.OrdenCompraRequest;
import co.edu.udea.canastaverde.application.dto.request.RecepcionOrdenRequest;
import co.edu.udea.canastaverde.application.dto.response.OrdenCompraResponse;
import co.edu.udea.canastaverde.application.dto.response.PaginaResponse;
import co.edu.udea.canastaverde.application.service.OrdenCompraService;
import co.edu.udea.canastaverde.domain.entity.enums.EstadoOrden;
import co.edu.udea.canastaverde.domain.security.Permisos;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ordenes-compra")
@RequiredArgsConstructor
@PreAuthorize(Permisos.ABASTECIMIENTO)
public class OrdenCompraController {

    private final OrdenCompraService ordenCompraService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrdenCompraResponse crear(@Valid @RequestBody OrdenCompraRequest request) {
        return ordenCompraService.crear(request);
    }

    @GetMapping
    public PaginaResponse<OrdenCompraResponse> buscar(
            @RequestParam(required = false) EstadoOrden estado,
            @RequestParam(required = false) Long proveedorId,
            @RequestParam(required = false) Long sucursalId,
            @PageableDefault(size = 20, sort = "fechaCreacion", direction = Sort.Direction.DESC) Pageable pageable) {
        return ordenCompraService.buscar(estado, proveedorId, sucursalId, pageable);
    }

    @GetMapping("/{id}")
    public OrdenCompraResponse obtener(@PathVariable Long id) {
        return ordenCompraService.obtener(id);
    }

    @PatchMapping("/{id}/aprobar")
    @PreAuthorize(Permisos.APROBACION_ORDENES)
    public OrdenCompraResponse aprobar(@PathVariable Long id) {
        return ordenCompraService.aprobar(id);
    }

    @PatchMapping("/{id}/recibir")
    @PreAuthorize(Permisos.RECEPCION_ORDENES)
    public OrdenCompraResponse recibir(@PathVariable Long id,
                                       @Valid @RequestBody(required = false) RecepcionOrdenRequest request) {
        return ordenCompraService.recibir(id, request);
    }

    @PatchMapping("/{id}/cancelar")
    public OrdenCompraResponse cancelar(@PathVariable Long id) {
        return ordenCompraService.cancelar(id);
    }
}
