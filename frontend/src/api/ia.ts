import { request } from "./client";

/**
 * Módulo de IA (RF-12 a RF-17). El backend todavía NO expone estos endpoints:
 * las rutas son la propuesta para implementarlos. Mientras no existan, la API responde
 * 404 y la interfaz muestra "Servicio de IA no disponible" (RNF-08).
 */
export interface RespuestaChat {
  respuesta: string;
}

export interface RecomendacionAgente {
  productoId?: number;
  producto?: string;
  sucursalId?: number;
  sucursal?: string;
  cantidadSugerida?: number;
  prioridad?: string;
  justificacion: string;
}

export interface ResultadoAgente {
  resumen: string;
  hallazgos: string[];
  criterios: string[];
  recomendaciones: RecomendacionAgente[];
}

export type TipoAgente = "inventario" | "comercial";

export const iaApi = {
  chat: (mensaje: string) => request<RespuestaChat>("POST", "/ia/chat", { body: { mensaje } }),
  ejecutarAgente: (tipo: TipoAgente) => request<ResultadoAgente>("POST", `/ia/agentes/${tipo}`, { body: {} }),
};

export const IA_NO_DISPONIBLE = "Servicio de IA no disponible";
export const ETIQUETA_IA = "Generado por IA – requiere validación";
