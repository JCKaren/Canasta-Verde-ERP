package co.edu.udea.canastaverde.domain.repository;

import co.edu.udea.canastaverde.domain.entity.Producto;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;

public interface ProductoRepository extends BaseRepository<Producto> {

    boolean existsByCodigoIgnoreCase(String codigo);

    boolean existsByCodigoIgnoreCaseAndIdNot(String codigo, Long id);

    boolean existsByCategoriaId(Long categoriaId);

    @EntityGraph(attributePaths = {"categoria", "proveedor"})
    Optional<Producto> findDetalleById(Long id);

    @EntityGraph(attributePaths = {"categoria", "proveedor"})
    List<Producto> findAll(Specification<Producto> filtro, Sort orden);
}
