import type { ApiErrorBody } from "../types";

/**
 * URL base de la API. Por defecto "/api": el servidor de Vite la redirige al backend
 * (ver `server.proxy` en vite.config.ts), así no hay problemas de CORS en desarrollo.
 * Para apuntar a otro servidor defina VITE_API_URL, por ejemplo http://localhost:9090/api.
 */
const API_URL = (import.meta.env.VITE_API_URL || "/api").replace(/\/$/, "");

export const SESSION_KEYS = ["cv_token", "cv_expira", "cv_usuario"] as const;
export const UNAUTHORIZED_EVENT = "cv:unauthorized";

export class ApiError extends Error {
  status: number;
  codigo: string;
  errores: { campo: string; mensaje: string }[];

  constructor(body: ApiErrorBody) {
    super(body.mensaje);
    this.name = "ApiError";
    this.status = body.estado;
    this.codigo = body.codigo;
    this.errores = body.errores ?? [];
  }

  /** Errores de validación indexados por campo, para pintarlos debajo de cada input. */
  fieldErrors(): Record<string, string> {
    return Object.fromEntries(this.errores.map((error) => [error.campo, error.mensaje]));
  }
}

export type QueryValue = string | number | boolean | null | undefined;

type Options = {
  body?: unknown;
  params?: object;
  auth?: boolean;
};

export function getToken() {
  return localStorage.getItem("cv_token");
}

export function clearSession() {
  SESSION_KEYS.forEach((key) => localStorage.removeItem(key));
}

function urlDeApi(path: string) {
  if (!path.startsWith("/") || path.startsWith("//") || path.includes("..")) {
    throw new ApiError({ estado: 0, codigo: "RUTA_INVALIDA", mensaje: "Ruta de API no válida" });
  }
  const base = new URL(API_URL, window.location.origin);
  const url = new URL(`${base.pathname.replace(/\/$/, "")}${path}`, base.origin);
  if (url.origin !== base.origin) {
    throw new ApiError({ estado: 0, codigo: "RUTA_INVALIDA", mensaje: "Ruta de API no válida" });
  }
  return url;
}

function construirQuery(params?: object) {
  const query = new URLSearchParams();
  Object.entries(params ?? {}).forEach(([key, value]: [string, QueryValue]) => {
    if (value != null && value !== "") query.set(key, String(value));
  });
  return query.toString();
}

function cabeceras(body: unknown, auth: boolean): Record<string, string> {
  const headers: Record<string, string> = {};
  if (body !== undefined) headers["Content-Type"] = "application/json";
  const token = auth ? getToken() : null;
  if (token) headers.Authorization = `Bearer ${token}`;
  return headers;
}

async function enviar(url: URL, method: string, body: unknown, auth: boolean) {
  try {
    return await fetch(url, {
      method,
      headers: cabeceras(body, auth),
      body: body === undefined ? undefined : JSON.stringify(body),
    });
  } catch {
    throw new ApiError({ estado: 0, codigo: "SIN_CONEXION", mensaje: "No fue posible conectar con el servidor" });
  }
}

function notificarSesionVencida() {
  clearSession();
  sessionStorage.setItem("cv_auth_message", "Su sesión expiró, inicie sesión de nuevo");
  window.dispatchEvent(new Event(UNAUTHORIZED_EVENT));
}

function errorPorDefecto(status: number): ApiErrorBody {
  if (status === 404) return { estado: status, codigo: "RUTA_NO_ENCONTRADA", mensaje: "La ruta solicitada no existe" };
  return { estado: status, codigo: "ERROR_INTERNO", mensaje: "Ocurrió un error inesperado, intente más tarde" };
}

async function lanzarError(response: Response): Promise<never> {
  const fallback = errorPorDefecto(response.status);
  const error = (await response.json().catch(() => fallback)) as Partial<ApiErrorBody>;
  throw new ApiError({ ...fallback, ...error });
}

async function leerCuerpo<T>(response: Response): Promise<T> {
  if (response.status === 204) return null as T;
  const text = await response.text();
  return (text ? JSON.parse(text) : null) as T;
}

export async function request<T>(method: string, path: string, { body, params, auth = true }: Options = {}): Promise<T> {
  const url = urlDeApi(path);
  url.search = construirQuery(params);
  const response = await enviar(url, method, body, auth);
  if (response.status === 401 && auth) notificarSesionVencida();
  if (!response.ok) await lanzarError(response);
  return leerCuerpo<T>(response);
}

export function errorMessage(error: unknown) {
  return error instanceof Error ? error.message : "Ocurrió un error inesperado";
}
