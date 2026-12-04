import type { EstadoOrden, OrdenCompraRequest, OrdenCompraResponse, PageParams, PaginaResponse } from "../types";
import { request } from "./client";

export type OrdenFiltro = PageParams & {
  estado?: EstadoOrden | "";
  proveedorId?: number | null;
  sucursalId?: number | null;
};

export const ordenesCompraApi = {
  crear: (body: OrdenCompraRequest) => request<OrdenCompraResponse>("POST", "/ordenes-compra", { body }),
  buscar: (filtro: OrdenFiltro) =>
    request<PaginaResponse<OrdenCompraResponse>>("GET", "/ordenes-compra", { params: filtro }),
  obtener: (id: number) => request<OrdenCompraResponse>("GET", `/ordenes-compra/${id}`),
  aprobar: (id: number) => request<OrdenCompraResponse>("PATCH", `/ordenes-compra/${id}/aprobar`),
  recibir: (id: number, fechaRecepcion: string | null) =>
    request<OrdenCompraResponse>("PATCH", `/ordenes-compra/${id}/recibir`, { body: { fechaRecepcion } }),
  cancelar: (id: number) => request<OrdenCompraResponse>("PATCH", `/ordenes-compra/${id}/cancelar`),
};
