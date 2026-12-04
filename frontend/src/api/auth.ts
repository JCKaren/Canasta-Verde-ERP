import type { LoginResponse, UsuarioResponse } from "../types";
import { request } from "./client";

export const authApi = {
  login: (email: string, password: string) =>
    request<LoginResponse>("POST", "/auth/login", { body: { email, password }, auth: false }),
  me: () => request<UsuarioResponse>("GET", "/auth/me"),
};
