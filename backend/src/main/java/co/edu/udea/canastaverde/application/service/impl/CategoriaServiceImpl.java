package co.edu.udea.canastaverde.application.service.impl;

import co.edu.udea.canastaverde.application.audit.Auditable;
import co.edu.udea.canastaverde.application.dto.request.CategoriaRequest;
import co.edu.udea.canastaverde.application.dto.response.CategoriaResponse;
import co.edu.udea.canastaverde.application.service.CategoriaService;
import co.edu.udea.canastaverde.application.support.Recursos;
import co.edu.udea.canastaverde.domain.entity.Categoria;
import co.edu.udea.canastaverde.domain.exception.BusinessRuleException;
import co.edu.udea.canastaverde.domain.exception.DuplicateResourceException;
import co.edu.udea.canastaverde.domain.repository.CategoriaRepository;
import co.edu.udea.canastaverde.domain.repository.ProductoRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CategoriaServiceImpl implements CategoriaService {

    private static final String ENTIDAD = "Categoría";

    private final CategoriaRepository categoriaRepository;
    private final ProductoRepository productoRepository;

    @Override
    @Transactional
    @Auditable(accion = "CREAR", entidad = ENTIDAD)
    public CategoriaResponse crear(CategoriaRequest request) {
        if (categoriaRepository.existsByNombreIgnoreCase(request.nombre().trim())) {
            throw new DuplicateResourceException(ENTIDAD, "nombre", request.nombre());
        }
        Categoria categoria = new Categoria();
        aplicar(categoria, request);
        return CategoriaResponse.from(categoriaRepository.save(categoria));
    }

    @Override
    @Transactional
    @Auditable(accion = "ACTUALIZAR", entidad = ENTIDAD)
    public CategoriaResponse actualizar(Long id, CategoriaRequest request) {
        Categoria categoria = Recursos.obtener(categoriaRepository, id, ENTIDAD);
        if (categoriaRepository.existsByNombreIgnoreCaseAndIdNot(request.nombre().trim(), id)) {
            throw new DuplicateResourceException(ENTIDAD, "nombre", request.nombre());
        }
        aplicar(categoria, request);
        return CategoriaResponse.from(categoria);
    }

    @Override
    @Transactional(readOnly = true)
    public CategoriaResponse obtener(Long id) {
        return CategoriaResponse.from(Recursos.obtener(categoriaRepository, id, ENTIDAD));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoriaResponse> listar() {
        return categoriaRepository.findAll(Sort.by("nombre")).stream().map(CategoriaResponse::from).toList();
    }

    @Override
    @Transactional
    @Auditable(accion = "ELIMINAR", entidad = ENTIDAD)
    public void eliminar(Long id) {
        Categoria categoria = Recursos.obtener(categoriaRepository, id, ENTIDAD);
        if (productoRepository.existsByCategoriaId(id)) {
            throw new BusinessRuleException("No se puede eliminar una categoría que tiene productos asociados");
        }
        categoriaRepository.delete(categoria);
    }

    private void aplicar(Categoria categoria, CategoriaRequest request) {
        categoria.setNombre(request.nombre().trim());
        categoria.setDescripcion(request.descripcion());
    }
}
