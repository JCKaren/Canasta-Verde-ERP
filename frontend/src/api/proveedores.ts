import type { ProveedorRequest, ProveedorResponse } from "../types";
import { request } from "./client";

export const proveedoresApi = {
  buscar: (filtro: { activo?: boolean | null; texto?: string } = {}) =>
    request<ProveedorResponse[]>("GET", "/proveedores", { params: filtro }),
  obtener: (id: number) => request<ProveedorResponse>("GET", `/proveedores/${id}`),
  crear: (body: ProveedorRequest) => request<ProveedorResponse>("POST", "/proveedores", { body }),
  actualizar: (id: number, body: ProveedorRequest) =>
    request<ProveedorResponse>("PUT", `/proveedores/${id}`, { body }),
  desactivar: (id: number) => request<ProveedorResponse>("DELETE", `/proveedores/${id}`),
  activar: (id: number) => request<ProveedorResponse>("PATCH", `/proveedores/${id}/activar`),
};
