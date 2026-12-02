package co.edu.udea.canastaverde.domain.repository;

import co.edu.udea.canastaverde.domain.entity.Cliente;

public interface ClienteRepository extends BaseRepository<Cliente> {

    boolean existsByDocumento(String documento);

    boolean existsByDocumentoAndIdNot(String documento, Long id);
}
