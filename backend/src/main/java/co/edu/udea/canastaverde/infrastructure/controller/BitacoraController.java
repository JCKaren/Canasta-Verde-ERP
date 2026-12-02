package co.edu.udea.canastaverde.infrastructure.controller;

import co.edu.udea.canastaverde.application.dto.response.BitacoraResponse;
import co.edu.udea.canastaverde.application.dto.response.PaginaResponse;
import co.edu.udea.canastaverde.application.service.BitacoraService;
import co.edu.udea.canastaverde.domain.entity.enums.TipoRegistro;
import co.edu.udea.canastaverde.domain.security.Permisos;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/bitacora")
@RequiredArgsConstructor
@PreAuthorize(Permisos.GERENTE)
public class BitacoraController {

    private final BitacoraService bitacoraService;

    @GetMapping
    public PaginaResponse<BitacoraResponse> buscar(@RequestParam(required = false) TipoRegistro tipo,
                                                   @RequestParam(required = false) String usuario,
                                                   @RequestParam(required = false) String entidad,
                                                   @RequestParam(required = false) LocalDate desde,
                                                   @RequestParam(required = false) LocalDate hasta,
                                                   @PageableDefault(size = 50, sort = "fecha", direction = Sort.Direction.DESC) Pageable pageable) {
        return bitacoraService.buscar(tipo, usuario, entidad, desde, hasta, pageable);
    }
}
