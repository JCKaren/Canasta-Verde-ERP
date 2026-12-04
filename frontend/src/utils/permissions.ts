import type { Rol } from "../types";

/**
 * Permisos por rol. Copia fiel de domain/security/Permisos.java del backend: si allá
 * cambia un @PreAuthorize, actualice aquí la misma acción. El backend sigue siendo quien
 * decide (responde 403); el frontend solo oculta lo que el rol no puede hacer.
 */
const G: Rol = "GERENTE";
const A: Rol = "ADMIN_SUCURSAL";
const C: Rol = "CAJERO";
const P: Rol = "COMPRADOR";

export const PERMISOS = {
  dashboard: [G, A, P],
  registrarVentas: [G, A, C],
  anularVentas: [G, A],
  verInventario: [G, A, C, P],
  gestionarInventario: [G, A],
  abastecimiento: [G, A, P], // alertas y órdenes: consultar, crear y cancelar
  aprobarOrdenes: [G, P],
  recibirOrdenes: [G, A],
  verProductos: [G, A, C, P],
  gestionarCatalogo: [G, P], // productos, proveedores y categorías
  verProveedores: [G, A, P],
  gestionarClientes: [G, A, C],
  gerente: [G], // sucursales (escritura), usuarios y bitácora
  asistenteIa: [G], // chatbot y agente comercial
  agenteInventario: [G, P], // agente analista de inventario: sus borradores de orden los aprueba el comprador
} as const satisfies Record<string, readonly Rol[]>;

export type Permiso = keyof typeof PERMISOS;

export function can(rol: Rol | undefined, permiso: Permiso) {
  return !!rol && (PERMISOS[permiso] as readonly Rol[]).includes(rol);
}

/** ADMIN_SUCURSAL y CAJERO solo operan sobre su sucursal (Rol.restringidoASucursal()). */
export function restringidoASucursal(rol: Rol | undefined) {
  return rol === "ADMIN_SUCURSAL" || rol === "CAJERO";
}

/** Pantalla inicial de cada rol después del login. */
export function homeFor(rol: Rol | undefined) {
  return rol === "CAJERO" ? "/ventas/nueva" : "/dashboard";
}
