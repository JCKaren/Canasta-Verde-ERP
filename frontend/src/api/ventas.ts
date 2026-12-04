import type { EstadoVenta, PageParams, PaginaResponse, VentaRequest, VentaResponse } from "../types";
import { request } from "./client";

export type VentaFiltro = PageParams & {
  sucursalId?: number | null;
  clienteId?: number | null;
  estado?: EstadoVenta | "";
  desde?: string;
  hasta?: string;
};

export const ventasApi = {
  registrar: (body: VentaRequest) => request<VentaResponse>("POST", "/ventas", { body }),
  buscar: (filtro: VentaFiltro) => request<PaginaResponse<VentaResponse>>("GET", "/ventas", { params: filtro }),
  obtener: (id: number) => request<VentaResponse>("GET", `/ventas/${id}`),
  anular: (id: number) => request<VentaResponse>("POST", `/ventas/${id}/anular`),
};
