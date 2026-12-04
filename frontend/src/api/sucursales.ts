import type { SucursalRequest, SucursalResponse } from "../types";
import { request } from "./client";

export const sucursalesApi = {
  listar: (soloActivas = false) => request<SucursalResponse[]>("GET", "/sucursales", { params: { soloActivas } }),
  crear: (body: SucursalRequest) => request<SucursalResponse>("POST", "/sucursales", { body }),
  actualizar: (id: number, body: SucursalRequest) =>
    request<SucursalResponse>("PUT", `/sucursales/${id}`, { body }),
  desactivar: (id: number) => request<SucursalResponse>("DELETE", `/sucursales/${id}`),
  activar: (id: number) => request<SucursalResponse>("PATCH", `/sucursales/${id}/activar`),
};
