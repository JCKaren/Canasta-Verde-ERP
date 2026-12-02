package co.edu.udea.canastaverde.domain.repository;

import co.edu.udea.canastaverde.domain.entity.Proveedor;

public interface ProveedorRepository extends BaseRepository<Proveedor> {

    boolean existsByNit(String nit);

    boolean existsByNitAndIdNot(String nit, Long id);
}
