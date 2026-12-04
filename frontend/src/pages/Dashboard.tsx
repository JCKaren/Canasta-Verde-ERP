import {
  ArrowRight,
  ChartColumn,
  ChartPie,
  Table2,
  CircleDollarSign,
  CalendarDays,
  MessageSquare,
  MoreVertical,
  PackageSearch,
  Printer,
  RefreshCcw,
  SlidersHorizontal,
  Sparkles,
  Store,
  Tag,
  TrendingUp,
  Upload,
  X,
} from "lucide-react";
import { useEffect, useMemo, useState, type ReactNode } from "react";
import { createPortal } from "react-dom";
import { Link, useNavigate } from "react-router-dom";
import {
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Line,
  LineChart,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts";
import { dashboardApi } from "../api/dashboard";
import { ventasApi } from "../api/ventas";
import { CategoriaSelect, SucursalSelect } from "../components/selects";
import { Button, Card, EmptyState, ErrorState, Modal, Skeleton, TrendPill } from "../components/ui";
import { useAuth } from "../context/AuthContext";
import { useApi, useCategorias, useSucursales } from "../hooks/useApi";
import type { DashboardResponse, KpiResponse, SucursalResponse, UsuarioResponse } from "../types";
import { downloadCsv } from "../utils/csv";
import { addDays, compactMoney, dateTime, money, number, percent, periodLabel, shortDate, toIsoDate } from "../utils/format";

const DONUT_COLORS = ["#12122B", "#2BD14F", "#E6F13A", "#7FA06A", "#BDEFF3", "#F59E0B"];
const BAR_COLORS = ["#E6F13A", "#2BD14F", "#7FA06A", "#BDEFF3"];
const GRANULARIDAD_LABEL = { DIA: "Día", SEMANA: "Semana", MES: "Mes" } as const;

type Preset = "mes" | "7" | "30" | "180" | "custom";
const PRESETS: { value: Exclude<Preset, "custom">; label: string }[] = [
  { value: "mes", label: "Este mes" },
  { value: "7", label: "Últimos 7 días" },
  { value: "30", label: "Últimos 30 días" },
  { value: "180", label: "Últimos 6 meses" },
];

function rangeFor(preset: Exclude<Preset, "custom">) {
  const now = new Date();
  if (preset === "mes") return { fechaInicio: toIsoDate(new Date(now.getFullYear(), now.getMonth(), 1)), fechaFin: toIsoDate(now) };
  return { fechaInicio: toIsoDate(addDays(now, -(Number(preset) - 1))), fechaFin: toIsoDate(now) };
}

function kpiValue(kpi: KpiResponse) {
  if (kpi.valor == null) return "—";
  if (kpi.unidad === "COP") return money(kpi.valor);
  if (kpi.unidad === "%") return percent(kpi.valor);
  return number(kpi.valor);
}

type PermisoIa = "asistenteIa" | "agenteInventario";

/** Cómo el chatbot y los agentes usan los mismos datos de este dashboard (requisito del dashboard gerencial). */
const USOS_IA: {
  icon: typeof MessageSquare;
  nombre: string;
  descripcion: string;
  datos: string[];
  nota: string;
  vista: "chat" | "inventario" | "comercial";
  permiso: PermisoIa;
  disponible: string;
}[] = [
  {
    icon: MessageSquare,
    nombre: "Chatbot",
    descripcion: "Responde preguntas en lenguaje natural consultando los mismos indicadores y tablas del ERP.",
    datos: ["Los 6 KPI", "Ventas por periodo, sucursal y categoría", "Inventario y órdenes de compra"],
    nota: "Ejemplo: “¿Qué sucursal tiene el menor nivel de ventas?”",
    vista: "chat",
    permiso: "asistenteIa",
    disponible: "Disponible para el gerente",
  },
  {
    icon: PackageSearch,
    nombre: "Agente de inventario",
    descripcion: "Prioriza la reposición de productos bajo el mínimo y genera borradores de orden que el comprador aprueba.",
    datos: ["Nivel de agotamiento", "Productos de baja rotación", "Tendencias del agente comercial"],
    nota: "Sus órdenes, una vez recibidas, alimentan el cumplimiento de pedidos.",
    vista: "inventario",
    permiso: "agenteInventario",
    disponible: "Disponible para gerente y comprador",
  },
  {
    icon: TrendingUp,
    nombre: "Agente comercial",
    descripcion: "Compara el periodo con el anterior, detecta productos en alza o en baja y sugiere acciones comerciales.",
    datos: ["Ventas totales y ticket promedio", "Margen bruto", "Ventas por sucursal y categoría"],
    nota: "Sus cifras se pueden contrastar con las gráficas de este dashboard.",
    vista: "comercial",
    permiso: "asistenteIa",
    disponible: "Disponible para el gerente",
  },
];

function AiUsageCard() {
  const { can } = useAuth();
  return (
    <Card className="ai-usage-card" title="Cómo usa la IA estos datos">
      <div className="ai-usage-grid">
        {USOS_IA.map(({ icon: Icon, ...uso }) => (
          <article className="ai-usage-item" key={uso.nombre}>
            <div className="ai-usage-head">
              <span className="ai-usage-icon"><Icon size={17} /></span>
              <strong>{uso.nombre}</strong>
            </div>
            <p>{uso.descripcion}</p>
            <div className="ai-usage-data">
              <small>Datos que consulta</small>
              <ul>{uso.datos.map((dato) => <li key={dato}>{dato}</li>)}</ul>
            </div>
            <p className="ai-usage-note">{uso.nota}</p>
            <div className="ai-usage-foot no-print">
              {can(uso.permiso) ? (
                <Link className="ai-usage-link" to={`/asistente?vista=${uso.vista}`}>
                  Abrir {uso.nombre.toLowerCase()} <ArrowRight size={14} />
                </Link>
              ) : (
                <small>{uso.disponible}</small>
              )}
            </div>
          </article>
        ))}
      </div>
      <p className="ai-usage-disclaimer">
        <Sparkles size={14} /> Las cifras provienen de las mismas consultas del backend que alimentan este dashboard. Las respuestas
        generadas por IA se identifican con una etiqueta y requieren validación humana.
      </p>
    </Card>
  );
}

function KpiDetail({ kpi }: Readonly<{ kpi: KpiResponse }>) {
  const [open, setOpen] = useState(false);
  return (
    <>
      <button className="icon-button" onClick={() => setOpen(true)} aria-label={`Ver ficha de ${kpi.nombre}`}>
        <MoreVertical size={18} />
      </button>
      <Modal open={open} onClose={() => setOpen(false)} title={`${kpi.codigo} · ${kpi.nombre}`}>
        <div className="kpi-detail-modal">
          <div><span>Definición</span><p>{kpi.definicion}</p></div>
          <div><span>Fórmula</span><p>{kpi.formula}</p></div>
          <div className="detail-grid">
            <div><span>Periodo</span><p>{kpi.periodo}</p></div>
            <div><span>Fuente de datos</span><p>{kpi.fuente}</p></div>
            <div><span>Valor</span><p>{kpiValue(kpi)}</p></div>
            <div><span>Meta</span><p>{kpi.meta}</p></div>
          </div>
          <div className="insight-box"><strong>Interpretación</strong><p>{kpi.interpretacion}</p></div>
        </div>
      </Modal>
    </>
  );
}

/** Lleva al módulo de Inventario filtrado por los productos de baja rotación del KPI. */
function rotacionUrl(kpi: KpiResponse, sucursalId: number | null) {
  const productos: { productoId: number }[] = kpi.detalle.productos ?? [];
  const params = new URLSearchParams({ rotacion: productos.map((p) => p.productoId).join(",") });
  if (sucursalId) params.set("sucursal", String(sucursalId));
  return `/inventario?${params.toString()}`;
}

function KpiCard({ kpi, action, children }: Readonly<{ kpi: KpiResponse; action?: ReactNode; children?: ReactNode }>) {
  return (
    <Card className="kpi-card">
      <div className="kpi-top">
        <p className="kpi-label">{kpi.nombre}</p>
        <KpiDetail kpi={kpi} />
      </div>
      <div className="kpi-value-row">
        <strong>{kpiValue(kpi)}</strong>
        {action}
      </div>
      <div className="kpi-body">{kpi.valor == null ? <p className="kpi-subtext">{kpi.interpretacion}</p> : children}</div>
    </Card>
  );
}

/** Tooltip de la dona: nombre de la categoría, valor y participación sobre el total. */
function CategoryTooltip({ active, payload, total }: Readonly<{ active?: boolean; payload?: { name: string; value: number }[]; total: number }>) {
  if (!active || !payload?.length) return null;
  const item = payload[0];
  return (
    <div className="chart-tooltip">
      <span>{item.name}</span>
      <strong>{money(item.value)}</strong>
      <small>{percent(total ? (item.value / total) * 100 : 0)} del total</small>
    </div>
  );
}

/** Botón de la esquina de una tarjeta de gráfico para alternar entre gráfico y tabla. */
function ChartModeToggle({ tabla, onChange, chartIcon }: Readonly<{ tabla: boolean; onChange: (tabla: boolean) => void; chartIcon: ReactNode }>) {
  return (
    <fieldset className="chart-mode no-print" aria-label="Modo de visualización">
      <button className={!tabla ? "active" : ""} onClick={() => onChange(false)} title="Ver gráfico" aria-pressed={!tabla}>{chartIcon}</button>
      <button className={tabla ? "active" : ""} onClick={() => onChange(true)} title="Ver tabla" aria-pressed={tabla}><Table2 size={15} /></button>
    </fieldset>
  );
}

/** Tabla ordenada de una serie con su total y la participación de cada fila. */
function SerieTable({ rows, columna, ordenar }: Readonly<{ rows: { etiqueta: string; valor: number }[]; columna: string; ordenar: boolean }>) {
  const total = rows.reduce((sum, row) => sum + row.valor, 0);
  const sorted = ordenar ? [...rows].sort((a, b) => b.valor - a.valor) : rows;
  return (
    <div className="table-scroll chart-table">
      <table className="data-table compact">
        <thead><tr><th>{columna}</th><th className="num">Ventas</th><th className="num">%</th></tr></thead>
        <tbody>
          {sorted.map((row) => (
            <tr key={row.etiqueta}>
              <td>{row.etiqueta}</td>
              <td className="amount">{money(row.valor)}</td>
              <td className="num">{percent(total ? (row.valor / total) * 100 : 0)}</td>
            </tr>
          ))}
        </tbody>
        <tfoot><tr><td>Total</td><td className="amount">{money(total)}</td><td className="num">{percent(total ? 100 : 0)}</td></tr></tfoot>
      </table>
    </div>
  );
}

function MoneyTooltip({ active, payload, label }: Readonly<{ active?: boolean; payload?: { value: number }[]; label?: string }>) {
  if (!active || !payload?.length) return null;
  return (
    <div className="chart-tooltip">
      <span>{label}</span>
      <strong>{money(payload[0].value)}</strong>
    </div>
  );
}

function textoCumplimiento(cumple: boolean | null) {
  if (cumple == null) return "Sin datos";
  return cumple ? "Sí" : "No";
}

function exportCsv(data: DashboardResponse, sucursal: string, categoria: string) {
  const g = data.graficos;
  downloadCsv(`dashboard_${data.filtro.fechaInicio}_${data.filtro.fechaFin}`, [
    ["Canasta Verde ERP - Dashboard gerencial"],
    ["Periodo", `${data.filtro.fechaInicio} a ${data.filtro.fechaFin}`],
    ["Sucursal", sucursal],
    ["Categoría", categoria],
    ["Generado", data.generadoEn],
    [],
    ["Código", "Indicador", "Valor", "Unidad", "Meta", "Cumple meta", "Interpretación"],
    ...data.kpis.map((k) => [k.codigo, k.nombre, k.valor, k.unidad, k.meta, textoCumplimiento(k.cumpleMeta), k.interpretacion]),
    [],
    ["Ventas por sucursal", "Valor"],
    ...g.ventasPorSucursal.map((s) => [s.etiqueta, s.valor]),
    [],
    [`Ventas por periodo (${GRANULARIDAD_LABEL[g.granularidad]})`, "Valor"],
    ...g.ventasPorPeriodo.map((s) => [s.etiqueta, s.valor]),
    [],
    ["Ventas por categoría", "Valor"],
    ...g.ventasPorCategoria.map((s) => [s.etiqueta, s.valor]),
    [],
    ["Código", "Producto más vendido", "Unidades", "Total"],
    ...g.productosMasVendidos.map((p) => [p.codigo, p.producto, p.unidades, p.total]),
    [],
    ["Interpretación"],
    ...data.interpretacion.map((linea) => [linea]),
  ]);
}

function DashboardSkeleton() {
  return (
    <>
      <div className="kpi-grid">{[1, 2, 3, 4, 5, 6].map((i) => <Skeleton key={i} height={120} />)}</div>
      <div className="dashboard-grid"><Skeleton height={340} /><Skeleton height={340} /></div>
    </>
  );
}

type KpiMap = Record<string, KpiResponse>;
const SIN_VENTAS = "Sin ventas en el periodo";

function KpiGrid({ kpi, sucursalId }: Readonly<{ kpi: KpiMap; sucursalId: number | null }>) {
  const { can } = useAuth();
  const ventas = kpi["KPI-1"];
  const margen = kpi["KPI-2"];
  const agotamiento = kpi["KPI-3"];
  const rotacion = kpi["KPI-4"];
  const pedidos = kpi["KPI-5"];
  const clientes = kpi["KPI-6"];
  const verRotacion = rotacion.valor != null && rotacion.valor > 0 && can("verInventario");
  return (
    <div className="kpi-grid">
      <KpiCard kpi={ventas} action={<TrendPill value={ventas.detalle.crecimientoPorcentual} />}>
        <p className="kpi-subtext">Ticket promedio {money(ventas.detalle.ticketPromedio)} · {number(ventas.detalle.numeroVentas)} ventas</p>
      </KpiCard>
      <KpiCard kpi={margen}>
        <p className="kpi-subtext">Utilidad bruta {money(margen.detalle.utilidadBruta)}</p>
      </KpiCard>
      <KpiCard kpi={pedidos}>
        <p className="kpi-subtext">{number(pedidos.detalle.ordenesEntregadasATiempo)} de {number(pedidos.detalle.ordenesQueDebianEntregarse)} órdenes a tiempo</p>
      </KpiCard>
      <KpiCard kpi={clientes} action={<TrendPill value={clientes.detalle.porcentajeRecurrentes} />}>
        <p className="kpi-subtext">{number(clientes.valor)} recurrentes de {number(clientes.detalle.clientesConCompra)} clientes que compraron</p>
      </KpiCard>
      <KpiCard kpi={agotamiento}>
        <p className="kpi-subtext">{number(agotamiento.detalle.registrosAgotados)} de {number(agotamiento.detalle.registrosInventario)} registros de inventario sin stock</p>
      </KpiCard>
      <KpiCard
        kpi={rotacion}
        action={
          verRotacion ? (
            <Link className="kpi-link" to={rotacionUrl(rotacion, sucursalId)}>
              Ver productos <ArrowRight size={14} />
            </Link>
          ) : undefined
        }
      >
        <p className="kpi-subtext">{percent(rotacion.detalle.porcentajeCatalogo)} del catálogo · menos de {rotacion.detalle.umbralUnidades} und. vendidas en {rotacion.detalle.ventanaDias} días</p>
      </KpiCard>
    </div>
  );
}

function PeriodoChart({ data }: Readonly<{ data: DashboardResponse }>) {
  const [tabla, setTabla] = useState(false);
  const granularidad = data.graficos.granularidad ?? "DIA";
  const serie = data.graficos.ventasPorPeriodo;
  let contenido: ReactNode = <EmptyState title={SIN_VENTAS} />;
  if (serie.length && tabla) {
    contenido = (
      <SerieTable
        rows={serie.map((s) => ({ etiqueta: periodLabel(s.etiqueta, granularidad), valor: s.valor }))}
        columna={GRANULARIDAD_LABEL[granularidad]}
        ordenar={false}
      />
    );
  } else if (serie.length) {
    contenido = (
      <ResponsiveContainer width="100%" height={280}>
        <LineChart data={serie.map((s) => ({ ...s, label: periodLabel(s.etiqueta, granularidad) }))} margin={{ top: 20, right: 20, left: 4, bottom: 0 }}>
          <CartesianGrid vertical={false} stroke="#ECECEC" strokeDasharray="4 5" />
          <XAxis dataKey="label" tickLine={false} axisLine={false} tick={{ fill: "#6B7280", fontSize: 12 }} dy={10} minTickGap={16} />
          <YAxis tickLine={false} axisLine={false} tick={{ fill: "#6B7280", fontSize: 12 }} tickFormatter={compactMoney} width={72} />
          <Tooltip content={<MoneyTooltip />} />
          <Line type="monotone" dataKey="valor" stroke="#D9E52B" strokeWidth={3} dot={false} activeDot={{ r: 6, fill: "#E6F13A", stroke: "#12122B", strokeWidth: 3 }} />
        </LineChart>
      </ResponsiveContainer>
    );
  }
  return (
    <Card
      className="chart-card"
      title="Ventas por periodo"
      action={<ChartModeToggle tabla={tabla} onChange={setTabla} chartIcon={<ChartColumn size={15} />} />}
    >
      {contenido}
    </Card>
  );
}

function CategoriaChart({ data }: Readonly<{ data: DashboardResponse }>) {
  const [tabla, setTabla] = useState(false);
  const serie = data.graficos.ventasPorCategoria;
  const total = serie.reduce((sum, item) => sum + item.valor, 0);
  let contenido: ReactNode = <EmptyState title={SIN_VENTAS} />;
  if (total > 0 && tabla) {
    contenido = <SerieTable rows={serie} columna="Categoría" ordenar />;
  } else if (total > 0) {
    contenido = (
      <div className="donut-layout">
        <div className="donut-wrap">
          <ResponsiveContainer width="100%" height="100%">
            <PieChart>
              <Pie
                data={serie}
                dataKey="valor"
                nameKey="etiqueta"
                cx="50%"
                cy="50%"
                innerRadius="64%"
                outerRadius="96%"
                paddingAngle={2}
                stroke="white"
                strokeWidth={3}
              >
                {serie.map((item, index) => <Cell key={item.etiqueta} fill={DONUT_COLORS[index % DONUT_COLORS.length]} />)}
              </Pie>
              <Tooltip content={<CategoryTooltip total={total} />} wrapperStyle={{ zIndex: 5 }} />
            </PieChart>
          </ResponsiveContainer>
          <div className="donut-center"><strong>{compactMoney(total)}</strong><span>Total</span></div>
        </div>
        <div className="donut-legend">
          {serie.map((item, index) => (
            <div key={item.etiqueta}>
              <i style={{ background: DONUT_COLORS[index % DONUT_COLORS.length] }} />
              <span>{item.etiqueta}</span>
              <b>{percent((item.valor / total) * 100)}</b>
            </div>
          ))}
        </div>
      </div>
    );
  }
  return (
    <Card
      className="chart-card"
      title="Ventas por categoría"
      action={<ChartModeToggle tabla={tabla} onChange={setTabla} chartIcon={<ChartPie size={15} />} />}
    >
      {contenido}
    </Card>
  );
}

function SucursalChart({ data, onVerVentas }: Readonly<{ data: DashboardResponse; onVerVentas: (nombre?: string) => void }>) {
  const { can } = useAuth();
  const serie = data.graficos.ventasPorSucursal;
  return (
    <Card
      className="chart-card"
      title="Ventas por sucursal"
      action={<div className="chart-legend"><span><i className="legend-yellow" />Ventas netas</span>{can("registrarVentas") && <small>Clic en una barra para ver sus ventas</small>}</div>}
    >
      {serie.length ? (
        <ResponsiveContainer width="100%" height={270}>
          <BarChart data={serie.map((s) => ({ ...s, label: s.etiqueta.replace("Canasta Verde ", "") }))} margin={{ top: 15, right: 15, left: 0, bottom: 0 }} maxBarSize={56}>
            <CartesianGrid vertical={false} stroke="#ECECEC" strokeDasharray="4 5" />
            <XAxis dataKey="label" tickLine={false} axisLine={false} tick={{ fill: "#4B5563", fontSize: 13 }} dy={9} />
            <YAxis tickLine={false} axisLine={false} tick={{ fill: "#6B7280", fontSize: 12 }} tickFormatter={compactMoney} width={72} />
            <Tooltip content={<MoneyTooltip />} cursor={{ fill: "#F7F8FA" }} />
            <Bar
              dataKey="valor"
              radius={[6, 6, 0, 0]}
              cursor={can("registrarVentas") ? "pointer" : undefined}
              onClick={(entry: { payload?: { etiqueta?: string } }) => onVerVentas(entry?.payload?.etiqueta)}
            >
              {serie.map((item, index) => <Cell key={item.etiqueta} fill={BAR_COLORS[index % BAR_COLORS.length]} />)}
            </Bar>
          </BarChart>
        </ResponsiveContainer>
      ) : (
        <EmptyState title={SIN_VENTAS} />
      )}
    </Card>
  );
}

function InterpretacionCard({ interpretacion }: Readonly<{ interpretacion: string[] }>) {
  return (
    <Card className="interpretation-card" title="Interpretación">
      <div className="insight-heading">
        <span><Sparkles size={16} /></span>
        <div><strong>Análisis del periodo</strong><small>Calculado a partir de los 6 KPI</small></div>
      </div>
      <ul>
        {interpretacion.map((item, index) => (
          <li className={index === 0 ? "primary-insight" : ""} key={item}>{item}</li>
        ))}
      </ul>
    </Card>
  );
}

function TopProductosCard({ data }: Readonly<{ data: DashboardResponse }>) {
  const productos = data.graficos.productosMasVendidos;
  return (
    <Card className="table-card" title="Productos más vendidos" action={<Link className="text-link" to="/productos">Ver catálogo</Link>}>
      {productos.length ? (
        <div className="table-scroll">
          <table className="data-table compact">
            <thead><tr><th>Código</th><th>Producto</th><th className="num">Unidades</th><th className="num">Total</th></tr></thead>
            <tbody>
              {productos.map((item) => (
                <tr key={item.productoId}>
                  <td><code>{item.codigo}</code></td>
                  <td><strong>{item.producto}</strong></td>
                  <td className="num">{number(item.unidades)}</td>
                  <td className="amount">{money(item.total)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      ) : (
        <EmptyState title={SIN_VENTAS} />
      )}
    </Card>
  );
}

function RecientesCard({ sucursalId }: Readonly<{ sucursalId: number | null }>) {
  const recientes = useApi(() => ventasApi.buscar({ size: 5, sort: "fecha,desc", sucursalId }), [sucursalId]);
  return (
    <Card className="recent-card" title="Ventas recientes" action={<Link className="text-link" to="/ventas">Ver todas</Link>}>
      {recientes.data?.contenido.length ? (
        <div className="recent-list">
          {recientes.data.contenido.map((sale) => (
            <div key={sale.id}>
              <span className="sale-icon"><CircleDollarSign size={16} /></span>
              <div><strong>Venta #{sale.id}</strong><small>{sale.sucursal.replace("Canasta Verde ", "")} · {dateTime(sale.fecha)}</small></div>
              <b>{money(sale.total)}</b>
            </div>
          ))}
        </div>
      ) : (
        <EmptyState title={recientes.loading ? "Cargando…" : "Sin ventas recientes"} />
      )}
    </Card>
  );
}

function DashboardContent({
  data,
  loading,
  sucursalId,
  onVerVentas,
}: Readonly<{ data: DashboardResponse; loading: boolean; sucursalId: number | null; onVerVentas: (nombre?: string) => void }>) {
  const { can } = useAuth();
  const kpi: KpiMap = Object.fromEntries(data.kpis.map((k) => [k.codigo, k]));
  return (
    <div className={loading ? "is-refreshing" : ""}>
      <KpiGrid kpi={kpi} sucursalId={sucursalId} />
      <div className="dashboard-grid">
        <PeriodoChart data={data} />
        <CategoriaChart data={data} />
      </div>
      <div className="dashboard-stack">
        <SucursalChart data={data} onVerVentas={onVerVentas} />
        <InterpretacionCard interpretacion={data.interpretacion} />
      </div>
      <div className={can("registrarVentas") ? "dashboard-grid" : "dashboard-block"}>
        <TopProductosCard data={data} />
        {can("registrarVentas") && <RecientesCard sucursalId={sucursalId} />}
      </div>
      <AiUsageCard />
    </div>
  );
}

function DashboardBody({
  data,
  loading,
  error,
  reload,
  sucursalId,
  onVerVentas,
}: Readonly<{
  data: DashboardResponse | null | undefined;
  loading: boolean;
  error: unknown;
  reload: () => void;
  sucursalId: number | null;
  onVerVentas: (nombre?: string) => void;
}>) {
  if (loading && !data) return <DashboardSkeleton />;
  if (error) return <ErrorState error={error} onRetry={reload} />;
  if (!data?.kpis.some((k) => k.codigo === "KPI-1")) return <EmptyState title="Sin información para los filtros seleccionados" />;
  return <DashboardContent data={data} loading={loading} sucursalId={sucursalId} onVerVentas={onVerVentas} />;
}

type FiltroDashboard = { fechaInicio: string; fechaFin: string; sucursalId: number | null; categoriaId: number | null };

function rangoInvalido(filtro: FiltroDashboard) {
  return !filtro.fechaInicio || !filtro.fechaFin || filtro.fechaInicio > filtro.fechaFin;
}

function etiquetaSucursal(restringido: boolean, user: UsuarioResponse | null, sucursales: SucursalResponse[], sucursalId: number | null) {
  if (restringido) return user?.sucursal ?? "";
  return sucursales.find((s) => s.id === sucursalId)?.nombre ?? "Todas las sucursales";
}

function BotonActualizado({ data, loading, onReload }: Readonly<{ data: DashboardResponse | null; loading: boolean; onReload: () => void }>) {
  const [slot, setSlot] = useState<HTMLElement | null>(null);
  useEffect(() => setSlot(document.getElementById("topbar-slot")), []);
  if (!slot || !data) return null;
  return createPortal(
    <button className="updated" onClick={onReload} title="Actualizar indicadores">
      <RefreshCcw size={14} className={loading ? "spin" : ""} /> Generado {dateTime(data.generadoEn)}
    </button>,
    slot,
  );
}

function PeriodTabs({ preset, onChoose }: Readonly<{ preset: Preset; onChoose: (value: Exclude<Preset, "custom">) => void }>) {
  return (
    <div className="period-tabs" role="tablist">
      {PRESETS.map((item) => (
        <button key={item.value} className={preset === item.value ? "active" : ""} onClick={() => onChoose(item.value)}>
          {item.label}
        </button>
      ))}
      {preset === "custom" && <button className="active">Personalizado</button>}
    </div>
  );
}

function FiltrosActivos({
  range,
  sucursalLabel,
  categoriaLabel,
  hayFiltros,
  onClear,
}: Readonly<{ range: { fechaInicio: string; fechaFin: string }; sucursalLabel: string; categoriaLabel: string; hayFiltros: boolean; onClear: () => void }>) {
  return (
    <div className="active-filters">
      <span><CalendarDays size={14} /> {shortDate(range.fechaInicio)} – {shortDate(range.fechaFin)}</span>
      <span><Store size={14} /> {sucursalLabel}</span>
      <span><Tag size={14} /> {categoriaLabel}</span>
      {hayFiltros && (
        <button className="chip-clear no-print" onClick={onClear}>
          <X size={13} /> Limpiar filtros
        </button>
      )}
    </div>
  );
}

function FiltroModal({
  open,
  inicial,
  onClose,
  onApply,
}: Readonly<{ open: boolean; inicial: FiltroDashboard; onClose: () => void; onApply: (filtro: FiltroDashboard) => void }>) {
  const [draft, setDraft] = useState(inicial);
  useEffect(() => {
    if (open) setDraft(inicial);
  }, [open, inicial]);
  const invalido = rangoInvalido(draft);
  return (
    <Modal
      open={open}
      onClose={onClose}
      title="Filtrar dashboard"
      footer={
        <>
          <Button variant="outline" onClick={onClose}>Cancelar</Button>
          <Button onClick={() => onApply(draft)} disabled={invalido}>Aplicar filtros</Button>
        </>
      }
    >
      <div className="form-grid">
        <label className="form-field">
          <span>Fecha inicial</span>
          <input type="date" value={draft.fechaInicio} max={draft.fechaFin} onChange={(e) => setDraft({ ...draft, fechaInicio: e.target.value })} />
        </label>
        <label className="form-field">
          <span>Fecha final</span>
          <input type="date" value={draft.fechaFin} min={draft.fechaInicio} max={toIsoDate(new Date())} onChange={(e) => setDraft({ ...draft, fechaFin: e.target.value })} />
        </label>
        <label className="form-field">
          <span>Sucursal</span>
          <SucursalSelect value={draft.sucursalId} onChange={(value) => setDraft({ ...draft, sucursalId: value })} />
        </label>
        <label className="form-field">
          <span>Categoría</span>
          <CategoriaSelect value={draft.categoriaId} onChange={(value) => setDraft({ ...draft, categoriaId: value })} />
        </label>
      </div>
      {draft.fechaInicio > draft.fechaFin && <p className="field-error">La fecha inicial no puede ser posterior a la final.</p>}
      <p className="field-hint">El periodo máximo es de 366 días. La granularidad (día, semana o mes) se ajusta según la duración.</p>
    </Modal>
  );
}

export default function Dashboard() {
  const { restringido, user, can } = useAuth();
  const [preset, setPreset] = useState<Preset>("mes");
  const [range, setRange] = useState(rangeFor("mes"));
  const [sucursalId, setSucursalId] = useState<number | null>(null);
  const [categoriaId, setCategoriaId] = useState<number | null>(null);
  const [filterOpen, setFilterOpen] = useState(false);

  const sucursales = useSucursales(true);
  const navigate = useNavigate();
  const categorias = useCategorias();

  const sucursalFiltro = restringido ? (user?.sucursalId ?? null) : sucursalId;
  const filtro = { ...range, sucursalId: sucursalFiltro, categoriaId };
  const { data, loading, error, reload } = useApi(() => dashboardApi.generar(filtro), [range.fechaInicio, range.fechaFin, sucursalId, categoriaId]);

  const sucursalLabel = etiquetaSucursal(restringido, user, sucursales, sucursalId);
  const categoriaLabel = categorias.find((c) => c.id === categoriaId)?.nombre ?? "Todas las categorías";
  const inicial = useMemo(() => ({ ...range, sucursalId, categoriaId }), [range, sucursalId, categoriaId]);

  function choosePreset(value: Exclude<Preset, "custom">) {
    setPreset(value);
    setRange(rangeFor(value));
  }

  function applyFilters(draft: FiltroDashboard) {
    if (rangoInvalido(draft)) return;
    setRange({ fechaInicio: draft.fechaInicio, fechaFin: draft.fechaFin });
    setSucursalId(draft.sucursalId);
    setCategoriaId(draft.categoriaId);
    setPreset("custom");
    setFilterOpen(false);
  }

  function verVentasSucursal(nombre?: string) {
    if (!nombre || !can("registrarVentas")) return;
    const sucursal = sucursales.find((item) => item.nombre === nombre);
    const params = new URLSearchParams({ desde: range.fechaInicio, hasta: range.fechaFin, estado: "CONFIRMADA" });
    if (sucursal) params.set("sucursal", String(sucursal.id));
    navigate(`/ventas?${params.toString()}`);
  }

  function clearFilters() {
    setSucursalId(null);
    setCategoriaId(null);
    choosePreset("mes");
  }

  return (
    <div className="dashboard">
      <BotonActualizado data={data} loading={loading} onReload={reload} />
      <div className="filter-row no-print">
        <PeriodTabs preset={preset} onChoose={choosePreset} />
        <div className="filter-actions">
          <Button disabled={!data} onClick={() => data && exportCsv(data, sucursalLabel, categoriaLabel)}>
            <Upload size={16} /> Exportar CSV
          </Button>
          <Button variant="outline" disabled={!data} onClick={() => window.print()}>
            <Printer size={16} /> PDF
          </Button>
          <Button variant="secondary" onClick={() => setFilterOpen(true)}>
            <SlidersHorizontal size={16} /> Filtrar
          </Button>
        </div>
      </div>

      <FiltrosActivos
        range={range}
        sucursalLabel={sucursalLabel}
        categoriaLabel={categoriaLabel}
        hayFiltros={preset !== "mes" || sucursalId != null || categoriaId != null}
        onClear={clearFilters}
      />

      <DashboardBody data={data} loading={loading} error={error} reload={reload} sucursalId={sucursalFiltro} onVerVentas={verVentasSucursal} />

      <FiltroModal open={filterOpen} inicial={inicial} onClose={() => setFilterOpen(false)} onApply={applyFilters} />
    </div>
  );
}
