package co.edu.udea.canastaverde.infrastructure.controller;

import co.edu.udea.canastaverde.application.dto.request.ProductoRequest;
import co.edu.udea.canastaverde.application.dto.response.ProductoResponse;
import co.edu.udea.canastaverde.application.service.ProductoService;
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
@RequestMapping("/api/productos")
@RequiredArgsConstructor
public class ProductoController {

    private final ProductoService productoService;

    @GetMapping
    public List<ProductoResponse> buscar(@RequestParam(required = false) Long categoriaId,
                                         @RequestParam(required = false) Long proveedorId,
                                         @RequestParam(required = false) Boolean activo,
                                         @RequestParam(required = false) String texto) {
        return productoService.buscar(categoriaId, proveedorId, activo, texto);
    }

    @GetMapping("/{id}")
    public ProductoResponse obtener(@PathVariable Long id) {
        return productoService.obtener(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(Permisos.GESTION_CATALOGO)
    public ProductoResponse crear(@Valid @RequestBody ProductoRequest request) {
        return productoService.crear(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize(Permisos.GESTION_CATALOGO)
    public ProductoResponse actualizar(@PathVariable Long id, @Valid @RequestBody ProductoRequest request) {
        return productoService.actualizar(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize(Permisos.GESTION_CATALOGO)
    public ProductoResponse desactivar(@PathVariable Long id) {
        return productoService.cambiarEstado(id, false);
    }

    @PatchMapping("/{id}/activar")
    @PreAuthorize(Permisos.GESTION_CATALOGO)
    public ProductoResponse activar(@PathVariable Long id) {
        return productoService.cambiarEstado(id, true);
    }
}
