package co.edu.udea.canastaverde.domain.repository;

import co.edu.udea.canastaverde.domain.entity.VentaConfirmada;
import co.edu.udea.canastaverde.domain.repository.projection.ComprasCliente;
import co.edu.udea.canastaverde.domain.repository.projection.ProductoVendido;
import co.edu.udea.canastaverde.domain.repository.projection.ResumenVentas;
import co.edu.udea.canastaverde.domain.repository.projection.TotalAgrupado;
import co.edu.udea.canastaverde.domain.repository.projection.UnidadesProducto;
import co.edu.udea.canastaverde.domain.repository.projection.VentaDiaria;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface VentaConfirmadaRepository extends Repository<VentaConfirmada, Long> {

    String NUEVO = "select new co.edu.udea.canastaverde.domain.repository.projection.";

    String FILTRO = " from VentaConfirmada m where m.fecha >= :desde and m.fecha < :hasta"
            + " and (:sucursalId is null or m.sucursalId = :sucursalId)"
            + " and (:categoriaId is null or m.categoriaId = :categoriaId)";

    @Query(NUEVO + "ResumenVentas(coalesce(sum(m.subtotal), 0), coalesce(sum(m.costo), 0), count(distinct m.ventaId))"
            + FILTRO)
    ResumenVentas resumir(LocalDateTime desde, LocalDateTime hasta, Long sucursalId, Long categoriaId);

    @Query(NUEVO + "TotalAgrupado(m.sucursalId, m.sucursal, sum(m.subtotal))" + FILTRO
            + " group by m.sucursalId, m.sucursal order by sum(m.subtotal) desc")
    List<TotalAgrupado> totalPorSucursal(LocalDateTime desde, LocalDateTime hasta, Long sucursalId, Long categoriaId);

    @Query(NUEVO + "TotalAgrupado(m.categoriaId, m.categoria, sum(m.subtotal))" + FILTRO
            + " group by m.categoriaId, m.categoria order by sum(m.subtotal) desc")
    List<TotalAgrupado> totalPorCategoria(LocalDateTime desde, LocalDateTime hasta, Long sucursalId, Long categoriaId);

    @Query(NUEVO + "VentaDiaria(cast(m.fecha as LocalDate), sum(m.subtotal))" + FILTRO
            + " group by cast(m.fecha as LocalDate) order by cast(m.fecha as LocalDate)")
    List<VentaDiaria> totalPorDia(LocalDateTime desde, LocalDateTime hasta, Long sucursalId, Long categoriaId);

    @Query(NUEVO + "ProductoVendido(m.productoId, m.codigo, m.producto, sum(m.cantidad), sum(m.subtotal))" + FILTRO
            + " group by m.productoId, m.codigo, m.producto order by sum(m.subtotal) desc")
    List<ProductoVendido> productosMasVendidos(LocalDateTime desde, LocalDateTime hasta, Long sucursalId,
                                               Long categoriaId, Pageable pageable);

    @Query(NUEVO + "UnidadesProducto(m.productoId, sum(m.cantidad))" + FILTRO + " group by m.productoId")
    List<UnidadesProducto> unidadesPorProducto(LocalDateTime desde, LocalDateTime hasta, Long sucursalId,
                                               Long categoriaId);

    @Query(NUEVO + "ComprasCliente(m.clienteId, count(distinct m.ventaId))" + FILTRO
            + " and m.clienteId is not null group by m.clienteId")
    List<ComprasCliente> comprasPorCliente(LocalDateTime desde, LocalDateTime hasta, Long sucursalId,
                                           Long categoriaId);
}
