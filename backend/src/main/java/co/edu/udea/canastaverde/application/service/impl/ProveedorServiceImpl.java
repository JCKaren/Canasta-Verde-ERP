package co.edu.udea.canastaverde.application.service.impl;

import co.edu.udea.canastaverde.application.audit.Auditable;
import co.edu.udea.canastaverde.application.dto.request.ProveedorRequest;
import co.edu.udea.canastaverde.application.dto.response.ProveedorResponse;
import co.edu.udea.canastaverde.application.service.ProveedorService;
import co.edu.udea.canastaverde.application.support.Recursos;
import co.edu.udea.canastaverde.domain.entity.Proveedor;
import co.edu.udea.canastaverde.domain.exception.DuplicateResourceException;
import co.edu.udea.canastaverde.domain.repository.ProveedorRepository;
import co.edu.udea.canastaverde.domain.repository.specification.Filtros;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProveedorServiceImpl implements ProveedorService {

    private static final String ENTIDAD = "Proveedor";

    private final ProveedorRepository proveedorRepository;

    @Override
    @Transactional
    @Auditable(accion = "CREAR", entidad = ENTIDAD)
    public ProveedorResponse crear(ProveedorRequest request) {
        if (proveedorRepository.existsByNit(request.nit())) {
            throw new DuplicateResourceException(ENTIDAD, "NIT", request.nit());
        }
        Proveedor proveedor = new Proveedor();
        proveedor.setActivo(true);
        aplicar(proveedor, request);
        return ProveedorResponse.from(proveedorRepository.save(proveedor));
    }

    @Override
    @Transactional
    @Auditable(accion = "ACTUALIZAR", entidad = ENTIDAD)
    public ProveedorResponse actualizar(Long id, ProveedorRequest request) {
        Proveedor proveedor = Recursos.obtener(proveedorRepository, id, ENTIDAD);
        if (proveedorRepository.existsByNitAndIdNot(request.nit(), id)) {
            throw new DuplicateResourceException(ENTIDAD, "NIT", request.nit());
        }
        aplicar(proveedor, request);
        return ProveedorResponse.from(proveedor);
    }

    @Override
    @Transactional(readOnly = true)
    public ProveedorResponse obtener(Long id) {
        return ProveedorResponse.from(Recursos.obtener(proveedorRepository, id, ENTIDAD));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProveedorResponse> buscar(Boolean activo, String texto) {
        return proveedorRepository.findAll(Specification.allOf(
                        Filtros.igual("activo", activo),
                        Filtros.contiene(texto, "razonSocial", "nit")),
                Sort.by("razonSocial")).stream()
                .map(ProveedorResponse::from)
                .toList();
    }

    @Override
    @Transactional
    @Auditable(accion = "CAMBIAR_ESTADO", entidad = ENTIDAD)
    public ProveedorResponse cambiarEstado(Long id, boolean activo) {
        Proveedor proveedor = Recursos.obtener(proveedorRepository, id, ENTIDAD);
        proveedor.setActivo(activo);
        return ProveedorResponse.from(proveedor);
    }

    private void aplicar(Proveedor proveedor, ProveedorRequest request) {
        proveedor.setNit(request.nit().trim());
        proveedor.setRazonSocial(request.razonSocial().trim());
        proveedor.setContacto(request.contacto());
        proveedor.setTelefono(request.telefono());
        proveedor.setEmail(request.email());
        proveedor.setTiempoEntregaDias(request.tiempoEntregaDias());
    }
}
