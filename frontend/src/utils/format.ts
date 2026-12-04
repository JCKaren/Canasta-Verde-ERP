// Formatos de presentación (es-CO). El backend envía LocalDate ("YYYY-MM-DD") y
// LocalDateTime ("YYYY-MM-DDTHH:mm:ss") en hora de Bogotá y SIN zona horaria: se
// interpretan tal cual, sin convertir zonas, para no correr la fecha un día.

const moneyFormat = new Intl.NumberFormat("es-CO", { style: "currency", currency: "COP", maximumFractionDigits: 0 });
const numberFormat = new Intl.NumberFormat("es-CO", { maximumFractionDigits: 0 });
const decimalFormat = new Intl.NumberFormat("es-CO", { maximumFractionDigits: 1 });

export const money = (value: number | null | undefined) => (value == null ? "—" : moneyFormat.format(value));
export const number = (value: number | null | undefined) => (value == null ? "—" : numberFormat.format(value));
export const percent = (value: number | null | undefined) =>
  value == null ? "—" : `${decimalFormat.format(value)} %`;

/** Monto abreviado para ejes de gráficos: $1,2 M, $850 mil. */
export function compactMoney(value: number) {
  if (Math.abs(value) >= 1_000_000) return `$${decimalFormat.format(value / 1_000_000)} M`;
  if (Math.abs(value) >= 1_000) return `$${numberFormat.format(value / 1_000)} mil`;
  return `$${numberFormat.format(value)}`;
}

const MESES = ["ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct", "nov", "dic"];

function partes(value: string) {
  const [fecha, hora = ""] = value.split("T");
  const [y, m, d] = fecha.split("-").map(Number);
  return { y, m, d, hora: hora.slice(0, 5) };
}

/** "2026-03-12" → "12 mar 2026". */
export function shortDate(value: string | null | undefined) {
  if (!value) return "—";
  const { y, m, d } = partes(value);
  return `${d} ${MESES[m - 1]} ${y}`;
}

/** "2026-03-12T15:53:00" → "12 mar 2026, 15:53" o "Hoy, 15:53". */
export function dateTime(value: string | null | undefined) {
  if (!value) return "—";
  const { hora } = partes(value);
  const fecha = value.slice(0, 10);
  return fecha === toIsoDate(new Date()) ? `Hoy, ${hora}` : `${shortDate(fecha)}, ${hora}`;
}

/** Etiqueta corta para el eje X según la granularidad del dashboard. */
export function periodLabel(value: string, granularidad: "DIA" | "SEMANA" | "MES") {
  const { y, m, d } = partes(value);
  if (granularidad === "MES") return `${MESES[m - 1]} ${String(y).slice(2)}`;
  if (granularidad === "SEMANA") return `Sem ${d} ${MESES[m - 1]}`;
  return `${d} ${MESES[m - 1]}`;
}

/** Fecha local del navegador en formato ISO "YYYY-MM-DD". */
export function toIsoDate(date: Date) {
  const y = date.getFullYear();
  const m = String(date.getMonth() + 1).padStart(2, "0");
  const d = String(date.getDate()).padStart(2, "0");
  return `${y}-${m}-${d}`;
}

export function addDays(date: Date, days: number) {
  const copy = new Date(date);
  copy.setDate(copy.getDate() + days);
  return copy;
}

export const today = () => toIsoDate(new Date());

export const initials = (name: string | null | undefined) =>
  (name ?? "?")
    .split(" ")
    .filter(Boolean)
    .slice(0, 2)
    .map((part) => part[0])
    .join("")
    .toUpperCase();
