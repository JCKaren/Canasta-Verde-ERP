// Tipos que reflejan exactamente los DTO del backend (co.edu.udea.canastaverde.application.dto).

export type Rol = "GERENTE" | "ADMIN_SUCURSAL" | "CAJERO" | "COMPRADOR";
export type EstadoVenta = "CONFIRMADA" | "ANULADA";
export type EstadoOrden = "PENDIENTE" | "APROBADA" | "RECIBIDA" | "CANCELADA";
export type OrigenOrden = "MANUAL" | "ALERTA" | "AGENTE";
export type EstadoAlerta = "ABIERTA" | "ATENDIDA";
export type TipoRegistro = "OPERACION" | "SEGURIDAD" | "AGENTE";
export type ResultadoRegistro = "EXITO" | "FALLO";
export type Granularidad = "DIA" | "SEMANA" | "MES";

/** LocalDate del backend: "YYYY-MM-DD". */
export type IsoDate = string;
/** LocalDateTime del backend (hora de Bogotá, sin zona): "YYYY-MM-DDTHH:mm:ss". */
export type IsoDateTime = string;

export interface PaginaResponse<T> {
  contenido: T[];
  pagina: number;
  tamano: number;
  totalElementos: number;
  totalPaginas: number;
}

export interface PageParams {
  page?: number;
  size?: number;
  sort?: string;
}

export interface ApiErrorBody {
  fecha?: string;
  estado: number;
  codigo: string;
  mensaje: string;
  ruta?: string;
  errores?: { campo: string; mensaje: string }[];
}

// ---------- Autenticación y usuarios ----------

export interface UsuarioResponse {
  id: number;
  nombre: string;
  email: string;
  rol: Rol;
  sucursalId: number | null;
  sucursal: string | null;
  activo: boolean;
}

export interface LoginResponse {
  token: string;
  tipo: "Bearer";
  expiraEn: string;
  usuario: UsuarioResponse;
}

export interface UsuarioRequest {
  nombre: string;
  email: string;
  password: string;
  rol: Rol;
  sucursalId: number | null;
}

// ---------- Maestros ----------

export interface SucursalResponse {
  id: number;
  nombre: string;
  direccion: string;
  ciudad: string;
  activa: boolean;
}

export interface SucursalRequest {
  nombre: string;
  direccion: string;
  ciudad: string;
}

export interface CategoriaResponse {
  id: number;
  nombre: string;
  descripcion: string | null;
}

export interface CategoriaRequest {
  nombre: string;
  descripcion: string | null;
}

export interface ProveedorResponse {
  id: number;
  nit: string;
  razonSocial: string;
  contacto: string | null;
  telefono: string | null;
  email: string | null;
  tiempoEntregaDias: number;
  activo: boolean;
}

export interface ProveedorRequest {
  nit: string;
  razonSocial: string;
  contacto: string | null;
  telefono: string | null;
  email: string | null;
  tiempoEntregaDias: number;
}

export interface ProductoResponse {
  id: number;
  codigo: string;
  nombre: string;
  categoriaId: number;
  categoria: string;
  proveedorId: number;
  proveedor: string;
  costoUnitario: number;
  precioVenta: number;
  margenUnitario: number;
  /** URL, ruta pública (/productos/…) o data URL de la imagen. */
  imagenUrl: string | null;
  activo: boolean;
}

export interface ProductoRequest {
  codigo: string;
  nombre: string;
  categoriaId: number;
  proveedorId: number;
  costoUnitario: number;
  precioVenta: number;
  imagenUrl?: string | null;
}

export interface ClienteResponse {
  id: number;
  documento: string;
  nombre: string;
  telefono: string | null;
  email: string | null;
  fechaRegistro: IsoDate;
}

export interface ClienteRequest {
  documento: string;
  nombre: string;
  telefono: string | null;
  email: string | null;
}

// ---------- Inventario y alertas ----------

export interface InventarioResponse {
  id: number;
  productoId: number;
  codigo: string;
  producto: string;
  categoria: string;
  sucursalId: number;
  sucursal: string;
  stockActual: number;
  stockMinimo: number;
  bajoMinimo: boolean;
  agotado: boolean;
  fechaActualizacion: IsoDateTime;
}

export interface InventarioRequest {
  productoId: number;
  sucursalId: number;
  stockInicial: number;
  stockMinimo: number;
}

export interface AlertaStockResponse {
  id: number;
  fecha: IsoDateTime;
  estado: EstadoAlerta;
  stockRegistrado: number;
  inventarioId: number;
  productoId: number;
  producto: string;
  sucursalId: number;
  sucursal: string;
  stockActual: number;
  stockMinimo: number;
  cantidadSugerida: number;
  ordenCompraId: number | null;
}

// ---------- Ventas ----------

export interface ItemRequest {
  productoId: number;
  cantidad: number;
}

export interface VentaRequest {
  sucursalId: number;
  clienteId: number | null;
  items: ItemRequest[];
}

export interface DetalleVentaResponse {
  productoId: number;
  codigo: string;
  producto: string;
  cantidad: number;
  precioUnitario: number;
  subtotal: number;
}

export interface VentaResponse {
  id: number;
  fecha: IsoDateTime;
  total: number;
  estado: EstadoVenta;
  sucursalId: number;
  sucursal: string;
  clienteId: number | null;
  cliente: string | null;
  registradaPor: string;
  detalles: DetalleVentaResponse[];
  alertasGeneradas: AlertaStockResponse[];
}

// ---------- Órdenes de compra ----------

export interface OrdenCompraRequest {
  proveedorId: number;
  sucursalId: number;
  fechaEsperada: IsoDate | null;
  items: ItemRequest[];
}

export interface DetalleOrdenResponse {
  productoId: number;
  codigo: string;
  producto: string;
  cantidad: number;
  costoUnitario: number;
  subtotal: number;
}

export interface OrdenCompraResponse {
  id: number;
  proveedorId: number;
  proveedor: string;
  sucursalId: number;
  sucursal: string;
  fechaCreacion: IsoDateTime;
  fechaEsperada: IsoDate | null;
  fechaRecepcion: IsoDate | null;
  estado: EstadoOrden;
  origen: OrigenOrden;
  total: number;
  creadaPor: string;
  aprobadaPor: string | null;
  entregadaATiempo: boolean;
  detalles: DetalleOrdenResponse[];
}

// ---------- Dashboard ----------

export interface DashboardFiltro {
  fechaInicio?: IsoDate;
  fechaFin?: IsoDate;
  sucursalId?: number | null;
  categoriaId?: number | null;
  granularidad?: Granularidad;
}

export interface KpiResponse {
  codigo: string;
  nombre: string;
  definicion: string;
  formula: string;
  periodo: string;
  fuente: string;
  unidad: "COP" | "%" | "productos" | "clientes";
  valor: number | null;
  meta: string;
  cumpleMeta: boolean | null;
  interpretacion: string;
  // Las claves dependen de cada KPI (ver application/kpi/impl en el backend).
  detalle: Record<string, any>;
}

export interface Serie {
  etiqueta: string;
  valor: number;
}

export interface ProductoTop {
  productoId: number;
  codigo: string;
  producto: string;
  unidades: number;
  total: number;
}

export interface DashboardResponse {
  filtro: {
    fechaInicio: IsoDate;
    fechaFin: IsoDate;
    sucursalId: number | null;
    categoriaId: number | null;
  };
  generadoEn: IsoDateTime;
  kpis: KpiResponse[];
  graficos: {
    ventasPorSucursal: Serie[];
    granularidad: Granularidad;
    ventasPorPeriodo: Serie[];
    ventasPorCategoria: Serie[];
    productosMasVendidos: ProductoTop[];
  };
  interpretacion: string[];
}

// ---------- Bitácora ----------

export interface BitacoraResponse {
  id: number;
  fecha: IsoDateTime;
  tipo: TipoRegistro;
  usuario: string;
  accion: string;
  entidad: string;
  detalle: string | null;
  resultado: ResultadoRegistro;
}
