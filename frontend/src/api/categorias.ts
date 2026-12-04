import type { CategoriaRequest, CategoriaResponse } from "../types";
import { request } from "./client";

export const categoriasApi = {
  listar: () => request<CategoriaResponse[]>("GET", "/categorias"),
  crear: (body: CategoriaRequest) => request<CategoriaResponse>("POST", "/categorias", { body }),
  actualizar: (id: number, body: CategoriaRequest) =>
    request<CategoriaResponse>("PUT", `/categorias/${id}`, { body }),
  eliminar: (id: number) => request<null>("DELETE", `/categorias/${id}`),
};
