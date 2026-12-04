import type { ClienteRequest, ClienteResponse, PageParams, PaginaResponse } from "../types";
import { request } from "./client";

export const clientesApi = {
  buscar: (filtro: PageParams & { texto?: string }) =>
    request<PaginaResponse<ClienteResponse>>("GET", "/clientes", { params: filtro }),
  obtener: (id: number) => request<ClienteResponse>("GET", `/clientes/${id}`),
  crear: (body: ClienteRequest) => request<ClienteResponse>("POST", "/clientes", { body }),
  actualizar: (id: number, body: ClienteRequest) => request<ClienteResponse>("PUT", `/clientes/${id}`, { body }),
};
