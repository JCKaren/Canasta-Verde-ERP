import type { OrdenCompraResponse, Serie } from "../types";
import { request } from "./client";

/**
 * Módulo de IA del backend (RF-12 a RF-17): chatbot con function calling y dos agentes.
 * Permisos (requisitos): chatbot y agente comercial → GERENTE; agente de inventario y borradores → GERENTE y COMPRADOR.
 * Si la API del modelo falla, el chatbot responde 503 "Servicio de IA no disponible" y los agentes
 * devuelven igual sus cálculos con analisis.iaDisponible = false (RNF-08).
 */

// ---------- Chatbot ----------

export interface MensajeChat {
  rol: "usuario" | "asistente";
  texto: string;
}

export interface ChatResponse {
  respuesta: string;
  etiqueta: string;
  herramientasUsadas: string[];
  modelo: string | null;
  generadoEn: string;
}

// ---------- Agentes ----------

export type Tendencia = "CRECIENTE" | "ESTABLE" | "DECRECIENTE" | "NUEVO" | "SIN_VENTAS";
export type Prioridad = "ALTA" | "MEDIA" | "BAJA";

/** Texto redactado por el modelo. Siempre trae la etiqueta de transparencia (RNF-11). */
export interface AnalisisIa {
  texto: string;
  iaDisponible: boolean;
  etiqueta: string;
  modelo: string | null;
}

export interface RecomendacionReposicion {
  inventarioId: number;
  productoId: number;
  codigo: string;
  producto: string;
  sucursalId: number;
  sucursal: string;
  proveedorId: number;
  proveedor: string;
  stockActual: number;
  stockMinimo: number;
  cantidadSugerida: number;
  tendenciaVentas: Tendencia;
  variacionVentasPorcentaje: number | null;
  puntaje: number;
  prioridad: Prioridad;
  motivo: string;
}

export interface ProductoBajaRotacion {
  productoId: number;
  codigo: string;
  nombre: string;
  stock: number;
  unidadesVendidas: number;
}

export interface InteraccionAgentes {
  agenteConsultado: string;
  consulta: string;
  fechaInicio: string;
  fechaFin: string;
  productosConTendencia: number;
  productosEnAlza: number;
  productosEnBaja: number;
}

export interface AnalisisInventarioResponse {
  agente: string;
  sucursalId: number | null;
  categoriaId: number | null;
  criterios: string[];
  recomendaciones: RecomendacionReposicion[];
  productosBajaRotacion: ProductoBajaRotacion[];
  interaccion: InteraccionAgentes | null;
  analisis: AnalisisIa;
  generadoEn: string;
}

export interface TendenciaProducto {
  productoId: number;
  codigo: string;
  producto: string;
  unidades: number;
  unidadesAnterior: number;
  ventas: number;
  variacionPorcentaje: number | null;
  tendencia: Tendencia;
}

export interface AnalisisComercialResponse {
  agente: string;
  fechaInicio: string;
  fechaFin: string;
  fechaInicioAnterior: string;
  fechaFinAnterior: string;
  sucursalId: number | null;
  resumen: {
    ventas: number;
    ventasAnterior: number;
    crecimientoPorcentaje: number | null;
    numeroVentas: number;
    ticketPromedio: number | null;
    margenBrutoPorcentaje: number | null;
  };
  ventasPorSucursal: { sucursalId: number; sucursal: string; ventas: number; ventasAnterior: number; variacionPorcentaje: number | null }[];
  ventasPorCategoria: Serie[];
  productosEnAlza: TendenciaProducto[];
  productosEnBaja: TendenciaProducto[];
  criterios: string[];
  analisis: AnalisisIa;
  generadoEn: string;
}

export interface ItemBorrador {
  productoId: number;
  sucursalId: number;
  cantidad: number;
}

export const iaApi = {
  chat: (mensaje: string, historial: MensajeChat[]) =>
    request<ChatResponse>("POST", "/chat", { body: { mensaje, historial } }),
  agenteInventario: (filtro: { sucursalId?: number | null; categoriaId?: number | null }) =>
    request<AnalisisInventarioResponse>("POST", "/agentes/inventario", { body: filtro }),
  crearBorradores: (items: ItemBorrador[]) =>
    request<OrdenCompraResponse[]>("POST", "/agentes/inventario/ordenes-borrador", { body: { items } }),
  agenteComercial: (filtro: { fechaInicio?: string; fechaFin?: string; sucursalId?: number | null }) =>
    request<AnalisisComercialResponse>("POST", "/agentes/comercial", { body: filtro }),
};

export const IA_NO_DISPONIBLE = "Servicio de IA no disponible";
export const ETIQUETA_IA = "Generado por IA – requiere validación";
