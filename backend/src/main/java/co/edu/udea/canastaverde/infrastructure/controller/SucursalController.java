package co.edu.udea.canastaverde.infrastructure.controller;

import co.edu.udea.canastaverde.application.dto.request.SucursalRequest;
import co.edu.udea.canastaverde.application.dto.response.SucursalResponse;
import co.edu.udea.canastaverde.application.service.SucursalService;
import co.edu.udea.canastaverde.domain.security.Permisos;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sucursales")
@RequiredArgsConstructor
public class SucursalController {

    private final SucursalService sucursalService;

    @GetMapping
    public List<SucursalResponse> listar(@RequestParam(defaultValue = "false") boolean soloActivas) {
        return sucursalService.listar(soloActivas);
    }

    @GetMapping("/{id}")
    public SucursalResponse obtener(@PathVariable Long id) {
        return sucursalService.obtener(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(Permisos.GERENTE)
    public SucursalResponse crear(@Valid @RequestBody SucursalRequest request) {
        return sucursalService.crear(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize(Permisos.GERENTE)
    public SucursalResponse actualizar(@PathVariable Long id, @Valid @RequestBody SucursalRequest request) {
        return sucursalService.actualizar(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize(Permisos.GERENTE)
    public SucursalResponse desactivar(@PathVariable Long id) {
        return sucursalService.cambiarEstado(id, false);
    }

    @PatchMapping("/{id}/activar")
    @PreAuthorize(Permisos.GERENTE)
    public SucursalResponse activar(@PathVariable Long id) {
        return sucursalService.cambiarEstado(id, true);
    }
}
