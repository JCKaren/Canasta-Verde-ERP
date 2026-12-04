import type { EstadoAlerta, EstadoOrden, EstadoVenta, OrigenOrden, ResultadoRegistro, Rol, TipoRegistro } from "../types";

export const ROL_LABEL: Record<Rol, string> = {
  GERENTE: "Gerente general",
  ADMIN_SUCURSAL: "Administrador de sucursal",
  CAJERO: "Cajero",
  COMPRADOR: "Encargado de compras",
};

export const ESTADO_VENTA_LABEL: Record<EstadoVenta, string> = { CONFIRMADA: "Confirmada", ANULADA: "Anulada" };

export const ESTADO_ORDEN_LABEL: Record<EstadoOrden, string> = {
  PENDIENTE: "Pendiente",
  APROBADA: "Aprobada",
  RECIBIDA: "Recibida",
  CANCELADA: "Cancelada",
};

export const ORIGEN_ORDEN_LABEL: Record<OrigenOrden, string> = { MANUAL: "Manual", ALERTA: "Alerta", AGENTE: "Agente IA" };

export const ESTADO_ALERTA_LABEL: Record<EstadoAlerta, string> = { ABIERTA: "Abierta", ATENDIDA: "Atendida" };

export const TIPO_REGISTRO_LABEL: Record<TipoRegistro, string> = {
  OPERACION: "Operación",
  SEGURIDAD: "Seguridad",
  AGENTE: "Agente IA",
};

export const RESULTADO_LABEL: Record<ResultadoRegistro, string> = { EXITO: "Éxito", FALLO: "Fallo" };

export type Tone = "green" | "red" | "amber" | "cyan" | "gray";

/** Color de cada estado para StatusBadge. */
export const TONE: Record<string, Tone> = {
  CONFIRMADA: "green",
  RECIBIDA: "green",
  EXITO: "green",
  ACTIVO: "green",
  NORMAL: "green",
  CUMPLE: "green",
  ANULADA: "red",
  CANCELADA: "red",
  FALLO: "red",
  INACTIVO: "red",
  AGOTADO: "red",
  NO_CUMPLE: "red",
  PENDIENTE: "amber",
  ABIERTA: "amber",
  BAJO_MINIMO: "amber",
  APROBADA: "cyan",
  ATENDIDA: "gray",
  SIN_DATOS: "gray",
  // Agentes de IA: prioridad de reposición y tendencia de ventas
  ALTA: "red",
  MEDIA: "amber",
  BAJA: "gray",
  CRECIENTE: "green",
  ESTABLE: "gray",
  DECRECIENTE: "red",
  NUEVO: "cyan",
  SIN_VENTAS: "gray",
};
