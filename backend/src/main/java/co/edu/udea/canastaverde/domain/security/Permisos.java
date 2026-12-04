package co.edu.udea.canastaverde.domain.security;

public final class Permisos {

    public static final String GERENTE = "hasRole('GERENTE')";
    public static final String GESTION_CATALOGO = "hasAnyRole('GERENTE','COMPRADOR')";
    public static final String CONSULTA_PROVEEDORES = "hasAnyRole('GERENTE','COMPRADOR','ADMIN_SUCURSAL')";
    public static final String GESTION_CLIENTES = "hasAnyRole('GERENTE','ADMIN_SUCURSAL','CAJERO')";
    public static final String GESTION_INVENTARIO = "hasAnyRole('GERENTE','ADMIN_SUCURSAL')";
    public static final String REGISTRO_VENTAS = "hasAnyRole('GERENTE','ADMIN_SUCURSAL','CAJERO')";
    public static final String ANULACION_VENTAS = "hasAnyRole('GERENTE','ADMIN_SUCURSAL')";
    public static final String ABASTECIMIENTO = "hasAnyRole('GERENTE','ADMIN_SUCURSAL','COMPRADOR')";
    public static final String APROBACION_ORDENES = "hasAnyRole('GERENTE','COMPRADOR')";
    public static final String RECEPCION_ORDENES = "hasAnyRole('GERENTE','ADMIN_SUCURSAL')";
    public static final String DASHBOARD = "hasAnyRole('GERENTE','ADMIN_SUCURSAL','COMPRADOR')";
    /** Chatbot y agente analista comercial (RF-12, RF-15): solo el gerente general. */
    public static final String ASISTENTE_IA = "hasRole('GERENTE')";
    /** Agente analista de inventario y sus borradores de orden (RF-14, RF-17): el comprador aprueba esas órdenes. */
    public static final String AGENTE_INVENTARIO = "hasAnyRole('GERENTE','COMPRADOR')";

    private Permisos() {
    }
}
