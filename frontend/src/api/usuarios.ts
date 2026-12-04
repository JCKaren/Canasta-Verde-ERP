import type { UsuarioRequest, UsuarioResponse } from "../types";
import { request } from "./client";

export const usuariosApi = {
  listar: () => request<UsuarioResponse[]>("GET", "/usuarios"),
  crear: (body: UsuarioRequest) => request<UsuarioResponse>("POST", "/usuarios", { body }),
  desactivar: (id: number) => request<UsuarioResponse>("DELETE", `/usuarios/${id}`),
  activar: (id: number) => request<UsuarioResponse>("PATCH", `/usuarios/${id}/activar`),
};
