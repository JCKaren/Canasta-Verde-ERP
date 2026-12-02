package co.edu.udea.canastaverde.domain.repository;

import co.edu.udea.canastaverde.domain.entity.Venta;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;

public interface VentaRepository extends BaseRepository<Venta> {

    @EntityGraph(attributePaths = {"sucursal", "usuario", "cliente", "detalles.producto"})
    Optional<Venta> findDetalleById(Long id);

    @EntityGraph(attributePaths = {"sucursal", "usuario", "cliente"})
    Page<Venta> findAll(Specification<Venta> filtro, Pageable pagina);
}
