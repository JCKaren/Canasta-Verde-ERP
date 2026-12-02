package co.edu.udea.canastaverde.domain.repository;

import co.edu.udea.canastaverde.domain.entity.Inventario;
import co.edu.udea.canastaverde.domain.repository.projection.StockProducto;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface InventarioRepository extends BaseRepository<Inventario> {

    boolean existsByProductoIdAndSucursalId(Long productoId, Long sucursalId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Inventario> findByProductoIdAndSucursalId(Long productoId, Long sucursalId);

    @EntityGraph(attributePaths = {"producto.categoria", "sucursal"})
    Optional<Inventario> findDetalleById(Long id);

    @EntityGraph(attributePaths = {"producto.categoria", "sucursal"})
    List<Inventario> findAll(Specification<Inventario> filtro, Sort orden);

    @Query("select new co.edu.udea.canastaverde.domain.repository.projection.StockProducto(p.id, p.codigo, p.nombre, sum(i.stockActual))"
            + " from Inventario i join i.producto p where p.activo = true"
            + " and (:sucursalId is null or i.sucursal.id = :sucursalId)"
            + " and (:categoriaId is null or p.categoria.id = :categoriaId)"
            + " group by p.id, p.codigo, p.nombre")
    List<StockProducto> stockPorProducto(Long sucursalId, Long categoriaId);
}
