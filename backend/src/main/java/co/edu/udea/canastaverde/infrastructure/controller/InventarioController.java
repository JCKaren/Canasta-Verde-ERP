package co.edu.udea.canastaverde.infrastructure.controller;

import co.edu.udea.canastaverde.application.dto.request.InventarioRequest;
import co.edu.udea.canastaverde.application.dto.request.StockMinimoRequest;
import co.edu.udea.canastaverde.application.dto.response.InventarioResponse;
import co.edu.udea.canastaverde.application.service.InventarioService;
import co.edu.udea.canastaverde.domain.security.Permisos;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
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
@RequestMapping("/api/inventarios")
@RequiredArgsConstructor
public class InventarioController {

    private final InventarioService inventarioService;

    @GetMapping
    public List<InventarioResponse> buscar(@RequestParam(required = false) Long sucursalId,
                                           @RequestParam(required = false) Long categoriaId,
                                           @RequestParam(defaultValue = "false") boolean soloBajoMinimo,
                                           @RequestParam(required = false) String texto) {
        return inventarioService.buscar(sucursalId, categoriaId, soloBajoMinimo, texto);
    }

    @GetMapping("/{id}")
    public InventarioResponse obtener(@PathVariable Long id) {
        return inventarioService.obtener(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(Permisos.GESTION_INVENTARIO)
    public InventarioResponse registrar(@Valid @RequestBody InventarioRequest request) {
        return inventarioService.registrar(request);
    }

    @PatchMapping("/{id}/stock-minimo")
    @PreAuthorize(Permisos.GESTION_INVENTARIO)
    public InventarioResponse configurarStockMinimo(@PathVariable Long id,
                                                    @Valid @RequestBody StockMinimoRequest request) {
        return inventarioService.configurarStockMinimo(id, request);
    }
}
