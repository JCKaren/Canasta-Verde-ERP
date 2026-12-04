import type { ProductoRequest, ProductoResponse } from "../types";
import { request } from "./client";

export type ProductoFiltro = {
  categoriaId?: number | null;
  proveedorId?: number | null;
  activo?: boolean | null;
  texto?: string;
};

export const productosApi = {
  buscar: (filtro: ProductoFiltro = {}) => request<ProductoResponse[]>("GET", "/productos", { params: filtro }),
  obtener: (id: number) => request<ProductoResponse>("GET", `/productos/${id}`),
  crear: (body: ProductoRequest) => request<ProductoResponse>("POST", "/productos", { body }),
  actualizar: (id: number, body: ProductoRequest) => request<ProductoResponse>("PUT", `/productos/${id}`, { body }),
  desactivar: (id: number) => request<ProductoResponse>("DELETE", `/productos/${id}`),
  activar: (id: number) => request<ProductoResponse>("PATCH", `/productos/${id}/activar`),
};
