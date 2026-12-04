import type { BitacoraResponse, PageParams, PaginaResponse, TipoRegistro } from "../types";
import { request } from "./client";

export type BitacoraFiltro = PageParams & {
  tipo?: TipoRegistro | "";
  usuario?: string;
  entidad?: string;
  desde?: string;
  hasta?: string;
};

export const bitacoraApi = {
  buscar: (filtro: BitacoraFiltro) =>
    request<PaginaResponse<BitacoraResponse>>("GET", "/bitacora", { params: filtro }),
};
