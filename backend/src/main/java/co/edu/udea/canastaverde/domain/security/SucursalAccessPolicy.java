package co.edu.udea.canastaverde.domain.security;

public interface SucursalAccessPolicy {

    void validar(Long sucursalId);

    Long resolverFiltro(Long sucursalSolicitada);
}
