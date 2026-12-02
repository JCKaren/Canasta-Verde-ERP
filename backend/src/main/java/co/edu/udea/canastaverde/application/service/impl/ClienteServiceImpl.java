package co.edu.udea.canastaverde.application.service.impl;

import co.edu.udea.canastaverde.application.audit.Auditable;
import co.edu.udea.canastaverde.application.dto.request.ClienteRequest;
import co.edu.udea.canastaverde.application.dto.response.ClienteResponse;
import co.edu.udea.canastaverde.application.dto.response.PaginaResponse;
import co.edu.udea.canastaverde.application.service.ClienteService;
import co.edu.udea.canastaverde.application.support.Recursos;
import co.edu.udea.canastaverde.domain.entity.Cliente;
import co.edu.udea.canastaverde.domain.exception.DuplicateResourceException;
import co.edu.udea.canastaverde.domain.repository.ClienteRepository;
import co.edu.udea.canastaverde.domain.repository.specification.Filtros;
import java.time.Clock;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ClienteServiceImpl implements ClienteService {

    private static final String ENTIDAD = "Cliente";

    private final ClienteRepository clienteRepository;
    private final Clock clock;

    @Override
    @Transactional
    @Auditable(accion = "CREAR", entidad = ENTIDAD)
    public ClienteResponse crear(ClienteRequest request) {
        if (clienteRepository.existsByDocumento(request.documento())) {
            throw new DuplicateResourceException(ENTIDAD, "documento", request.documento());
        }
        Cliente cliente = new Cliente();
        cliente.setFechaRegistro(LocalDate.now(clock));
        aplicar(cliente, request);
        return ClienteResponse.from(clienteRepository.save(cliente));
    }

    @Override
    @Transactional
    @Auditable(accion = "ACTUALIZAR", entidad = ENTIDAD)
    public ClienteResponse actualizar(Long id, ClienteRequest request) {
        Cliente cliente = Recursos.obtener(clienteRepository, id, ENTIDAD);
        if (clienteRepository.existsByDocumentoAndIdNot(request.documento(), id)) {
            throw new DuplicateResourceException(ENTIDAD, "documento", request.documento());
        }
        aplicar(cliente, request);
        return ClienteResponse.from(cliente);
    }

    @Override
    @Transactional(readOnly = true)
    public ClienteResponse obtener(Long id) {
        return ClienteResponse.from(Recursos.obtener(clienteRepository, id, ENTIDAD));
    }

    @Override
    @Transactional(readOnly = true)
    public PaginaResponse<ClienteResponse> buscar(String texto, Pageable pageable) {
        return PaginaResponse.from(clienteRepository.findAll(Filtros.contiene(texto, "nombre", "documento"), pageable), ClienteResponse::from);
    }

    private void aplicar(Cliente cliente, ClienteRequest request) {
        cliente.setDocumento(request.documento().trim());
        cliente.setNombre(request.nombre().trim());
        cliente.setTelefono(request.telefono());
        cliente.setEmail(request.email());
    }
}
