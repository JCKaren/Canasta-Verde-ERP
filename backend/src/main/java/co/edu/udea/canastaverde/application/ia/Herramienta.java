package co.edu.udea.canastaverde.application.ia;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import tools.jackson.databind.JsonNode;

/**
 * Función de negocio que el modelo puede invocar (function calling). El modelo solo ve el nombre, la descripción
 * y el esquema de parámetros; la ejecución ocurre en el backend con los servicios del ERP.
 *
 * @param nombre      identificador que el modelo usa para pedir la función
 * @param descripcion explica al modelo cuándo usarla
 * @param parametros  esquema JSON (OpenAPI) de los argumentos; {@code null} si la función no recibe argumentos
 * @param accion      código que se ejecuta con los argumentos que envía el modelo
 */
public record Herramienta(String nombre, String descripcion, Map<String, Object> parametros,
                          Function<JsonNode, Object> accion) {

    private static final String CLAVE_TIPO = "type";
    private static final String CLAVE_DESCRIPCION = "description";

    public static Map<String, Object> objeto(Map<String, Object> propiedades, String... requeridos) {
        Map<String, Object> esquema = new LinkedHashMap<>();
        esquema.put(CLAVE_TIPO, "object");
        esquema.put("properties", propiedades);
        if (requeridos.length > 0) {
            esquema.put("required", List.of(requeridos));
        }
        return esquema;
    }

    public static Map<String, Object> texto(String descripcion) {
        return Map.of(CLAVE_TIPO, "string", CLAVE_DESCRIPCION, descripcion);
    }

    public static Map<String, Object> entero(String descripcion) {
        return Map.of(CLAVE_TIPO, "integer", CLAVE_DESCRIPCION, descripcion);
    }

    public static Map<String, Object> opciones(String descripcion, String... valores) {
        return Map.of(CLAVE_TIPO, "string", CLAVE_DESCRIPCION, descripcion, "enum", List.of(valores));
    }
}
