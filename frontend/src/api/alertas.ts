import type { AlertaStockResponse, EstadoAlerta, OrdenCompraResponse } from "../types";
import { request } from "./client";

export const alertasApi = {
  buscar: (filtro: { estado?: EstadoAlerta; sucursalId?: number | null }) =>
    request<AlertaStockResponse[]>("GET", "/alertas", { params: filtro }),
  generarOrden: (id: number, body: { cantidad?: number; fechaEsperada?: string | null }) =>
    request<OrdenCompraResponse>("POST", `/alertas/${id}/orden-compra`, { body }),
};
