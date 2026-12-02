package co.edu.udea.canastaverde.infrastructure.controller;

import co.edu.udea.canastaverde.application.dto.request.ProveedorRequest;
import co.edu.udea.canastaverde.application.dto.response.ProveedorResponse;
import co.edu.udea.canastaverde.application.service.ProveedorService;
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
@RequestMapping("/api/proveedores")
@RequiredArgsConstructor
public class ProveedorController {

    private final ProveedorService proveedorService;

    @GetMapping
    @PreAuthorize(Permisos.CONSULTA_PROVEEDORES)
    public List<ProveedorResponse> buscar(@RequestParam(required = false) Boolean activo,
                                          @RequestParam(required = false) String texto) {
        return proveedorService.buscar(activo, texto);
    }

    @GetMapping("/{id}")
    @PreAuthorize(Permisos.CONSULTA_PROVEEDORES)
    public ProveedorResponse obtener(@PathVariable Long id) {
        return proveedorService.obtener(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(Permisos.GESTION_CATALOGO)
    public ProveedorResponse crear(@Valid @RequestBody ProveedorRequest request) {
        return proveedorService.crear(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize(Permisos.GESTION_CATALOGO)
    public ProveedorResponse actualizar(@PathVariable Long id, @Valid @RequestBody ProveedorRequest request) {
        return proveedorService.actualizar(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize(Permisos.GESTION_CATALOGO)
    public ProveedorResponse desactivar(@PathVariable Long id) {
        return proveedorService.cambiarEstado(id, false);
    }

    @PatchMapping("/{id}/activar")
    @PreAuthorize(Permisos.GESTION_CATALOGO)
    public ProveedorResponse activar(@PathVariable Long id) {
        return proveedorService.cambiarEstado(id, true);
    }
}
