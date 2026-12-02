package co.edu.udea.canastaverde.domain.repository;

import co.edu.udea.canastaverde.domain.entity.AlertaStock;
import co.edu.udea.canastaverde.domain.entity.enums.EstadoAlerta;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;

public interface AlertaStockRepository extends BaseRepository<AlertaStock> {

    boolean existsByInventarioIdAndEstado(Long inventarioId, EstadoAlerta estado);

    @EntityGraph(attributePaths = {"inventario.producto.proveedor", "inventario.sucursal"})
    Optional<AlertaStock> findDetalleById(Long id);

    @EntityGraph(attributePaths = {"inventario.producto", "inventario.sucursal", "ordenCompra"})
    List<AlertaStock> findAll(Specification<AlertaStock> filtro, Sort orden);
}
