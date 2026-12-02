package co.edu.udea.canastaverde.application.service.impl;

import co.edu.udea.canastaverde.application.dto.response.BitacoraResponse;
import co.edu.udea.canastaverde.application.dto.response.PaginaResponse;
import co.edu.udea.canastaverde.application.service.BitacoraService;
import co.edu.udea.canastaverde.application.support.Periodo;
import co.edu.udea.canastaverde.application.support.PeriodoResolver;
import co.edu.udea.canastaverde.domain.entity.Bitacora;
import co.edu.udea.canastaverde.domain.entity.enums.ResultadoRegistro;
import co.edu.udea.canastaverde.domain.entity.enums.TipoRegistro;
import co.edu.udea.canastaverde.domain.repository.BitacoraRepository;
import co.edu.udea.canastaverde.domain.repository.specification.Filtros;
import co.edu.udea.canastaverde.domain.security.CurrentUserProvider;
import co.edu.udea.canastaverde.domain.security.UsuarioAutenticado;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BitacoraServiceImpl implements BitacoraService {

    private static final String USUARIO_ANONIMO = "anonimo";

    private final BitacoraRepository bitacoraRepository;
    private final CurrentUserProvider currentUserProvider;
    private final PeriodoResolver periodoResolver;
    private final Clock clock;

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrar(TipoRegistro tipo, String accion, String entidad, String detalle, ResultadoRegistro resultado) {
        String usuario = currentUserProvider.buscarActual().map(UsuarioAutenticado::email).orElse(USUARIO_ANONIMO);
        registrarComo(usuario, tipo, accion, entidad, detalle, resultado);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrarComo(String usuario, TipoRegistro tipo, String accion, String entidad, String detalle, ResultadoRegistro resultado) {
        bitacoraRepository.save(Bitacora.builder()
                .fecha(LocalDateTime.now(clock))
                .tipo(tipo)
                .usuario(usuario)
                .accion(accion)
                .entidad(entidad)
                .detalle(detalle)
                .resultado(resultado)
                .build());
    }

    @Override
    @Transactional(readOnly = true)
    public PaginaResponse<BitacoraResponse> buscar(TipoRegistro tipo, String usuario, String entidad, LocalDate desde, LocalDate hasta, Pageable pageable) {
        Periodo periodo = periodoResolver.bitacora(desde, hasta);
        return PaginaResponse.from(
                bitacoraRepository.findAll(Specification.allOf(
                        Filtros.igual("tipo", tipo),
                        Filtros.contiene(usuario, "usuario"),
                        Filtros.contiene(entidad, "entidad"),
                        Filtros.desde("fecha", periodo.inicio()),
                        Filtros.antesDe("fecha", periodo.finExclusivo())), pageable),
                BitacoraResponse::from);
    }
}
