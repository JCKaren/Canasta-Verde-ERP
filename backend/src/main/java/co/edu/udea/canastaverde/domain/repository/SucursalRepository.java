package co.edu.udea.canastaverde.domain.repository;

import co.edu.udea.canastaverde.domain.entity.Sucursal;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SucursalRepository extends JpaRepository<Sucursal, Long> {

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);

    List<Sucursal> findByActivaTrueOrderByNombre();
}
