import type { InventarioRequest, InventarioResponse } from "../types";
import { request } from "./client";

export type InventarioFiltro = {
  sucursalId?: number | null;
  categoriaId?: number | null;
  soloBajoMinimo?: boolean;
  texto?: string;
};

export const inventariosApi = {
  buscar: (filtro: InventarioFiltro) => request<InventarioResponse[]>("GET", "/inventarios", { params: filtro }),
  obtener: (id: number) => request<InventarioResponse>("GET", `/inventarios/${id}`),
  registrar: (body: InventarioRequest) => request<InventarioResponse>("POST", "/inventarios", { body }),
  configurarStockMinimo: (id: number, stockMinimo: number) =>
    request<InventarioResponse>("PATCH", `/inventarios/${id}/stock-minimo`, { body: { stockMinimo } }),
};
