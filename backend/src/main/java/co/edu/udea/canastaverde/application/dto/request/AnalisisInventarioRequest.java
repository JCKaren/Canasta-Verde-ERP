package co.edu.udea.canastaverde.application.dto.request;

/** Parámetros del agente analista de inventario. Ambos son opcionales. */
public record AnalisisInventarioRequest(Long sucursalId, Long categoriaId) {

    public static AnalisisInventarioRequest vacio() {
        return new AnalisisInventarioRequest(null, null);
    }
}
