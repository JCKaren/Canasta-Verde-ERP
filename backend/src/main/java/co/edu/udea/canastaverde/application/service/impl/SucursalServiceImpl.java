package co.edu.udea.canastaverde.application.service.impl;

import co.edu.udea.canastaverde.application.audit.Auditable;
import co.edu.udea.canastaverde.application.dto.request.SucursalRequest;
import co.edu.udea.canastaverde.application.dto.response.SucursalResponse;
import co.edu.udea.canastaverde.application.service.SucursalService;
import co.edu.udea.canastaverde.application.support.Recursos;
import co.edu.udea.canastaverde.domain.entity.Sucursal;
import co.edu.udea.canastaverde.domain.exception.DuplicateResourceException;
import co.edu.udea.canastaverde.domain.repository.SucursalRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SucursalServiceImpl implements SucursalService {

    private static final String ENTIDAD = "Sucursal";

    private final SucursalRepository sucursalRepository;

    @Override
    @Transactional
    @Auditable(accion = "CREAR", entidad = ENTIDAD)
    public SucursalResponse crear(SucursalRequest request) {
        if (sucursalRepository.existsByNombreIgnoreCase(request.nombre().trim())) {
            throw new DuplicateResourceException(ENTIDAD, "nombre", request.nombre());
        }
        Sucursal sucursal = new Sucursal();
        sucursal.setActiva(true);
        aplicar(sucursal, request);
        return SucursalResponse.from(sucursalRepository.save(sucursal));
    }

    @Override
    @Transactional
    @Auditable(accion = "ACTUALIZAR", entidad = ENTIDAD)
    public SucursalResponse actualizar(Long id, SucursalRequest request) {
        Sucursal sucursal = Recursos.obtener(sucursalRepository, id, ENTIDAD);
        if (sucursalRepository.existsByNombreIgnoreCaseAndIdNot(request.nombre().trim(), id)) {
            throw new DuplicateResourceException(ENTIDAD, "nombre", request.nombre());
        }
        aplicar(sucursal, request);
        return SucursalResponse.from(sucursal);
    }

    @Override
    @Transactional(readOnly = true)
    public SucursalResponse obtener(Long id) {
        return SucursalResponse.from(Recursos.obtener(sucursalRepository, id, ENTIDAD));
    }

    @Override
    @Transactional(readOnly = true)
    public List<SucursalResponse> listar(boolean soloActivas) {
        List<Sucursal> sucursales = soloActivas
                ? sucursalRepository.findByActivaTrueOrderByNombre()
                : sucursalRepository.findAll(Sort.by("nombre"));
        return sucursales.stream().map(SucursalResponse::from).toList();
    }

    @Override
    @Transactional
    @Auditable(accion = "CAMBIAR_ESTADO", entidad = ENTIDAD)
    public SucursalResponse cambiarEstado(Long id, boolean activa) {
        Sucursal sucursal = Recursos.obtener(sucursalRepository, id, ENTIDAD);
        sucursal.setActiva(activa);
        return SucursalResponse.from(sucursal);
    }

    private void aplicar(Sucursal sucursal, SucursalRequest request) {
        sucursal.setNombre(request.nombre().trim());
        sucursal.setDireccion(request.direccion().trim());
        sucursal.setCiudad(request.ciudad().trim());
    }
}
