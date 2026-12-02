package co.edu.udea.canastaverde.domain.repository;

import co.edu.udea.canastaverde.domain.entity.OrdenCompra;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;

public interface OrdenCompraRepository extends BaseRepository<OrdenCompra> {

    @EntityGraph(attributePaths = {"proveedor", "sucursal", "creadaPor", "aprobadaPor", "detalles.producto"})
    Optional<OrdenCompra> findDetalleById(Long id);

    @EntityGraph(attributePaths = {"proveedor", "sucursal", "creadaPor", "aprobadaPor"})
    Page<OrdenCompra> findAll(Specification<OrdenCompra> filtro, Pageable pagina);
}
