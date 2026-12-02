package co.edu.udea.canastaverde.infrastructure.controller;

import co.edu.udea.canastaverde.application.dto.request.ClienteRequest;
import co.edu.udea.canastaverde.application.dto.response.ClienteResponse;
import co.edu.udea.canastaverde.application.dto.response.PaginaResponse;
import co.edu.udea.canastaverde.application.service.ClienteService;
import co.edu.udea.canastaverde.domain.security.Permisos;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/clientes")
@RequiredArgsConstructor
@PreAuthorize(Permisos.GESTION_CLIENTES)
public class ClienteController {

    private final ClienteService clienteService;

    @GetMapping
    public PaginaResponse<ClienteResponse> buscar(@RequestParam(required = false) String texto,
                                                  @PageableDefault(size = 20, sort = "nombre") Pageable pageable) {
        return clienteService.buscar(texto, pageable);
    }

    @GetMapping("/{id}")
    public ClienteResponse obtener(@PathVariable Long id) {
        return clienteService.obtener(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ClienteResponse crear(@Valid @RequestBody ClienteRequest request) {
        return clienteService.crear(request);
    }

    @PutMapping("/{id}")
    public ClienteResponse actualizar(@PathVariable Long id, @Valid @RequestBody ClienteRequest request) {
        return clienteService.actualizar(id, request);
    }
}
