import {
  ChevronLeft,
  ChevronRight,
  CircleAlert,
  Inbox,
  Loader2,
  RefreshCcw,
  Search,
  TrendingDown,
  TrendingUp,
  X,
  type LucideIcon,
} from "lucide-react";
import { useEffect, useState, type ButtonHTMLAttributes, type ReactNode } from "react";
import { errorMessage } from "../api/client";
import { TONE } from "../utils/labels";
import { number } from "../utils/format";
import type { PaginaResponse } from "../types";

// ---------- Botones ----------

type ButtonProps = ButtonHTMLAttributes<HTMLButtonElement> & {
  variant?: "primary" | "secondary" | "outline" | "danger" | "ghost";
  size?: "md" | "sm";
  loading?: boolean;
};

export function Button({
  children,
  variant = "primary",
  size = "md",
  loading = false,
  className = "",
  disabled,
  type = "button",
  ...props
}: ButtonProps) {
  return (
    <button
      type={type}
      className={`btn btn-${variant} btn-${size} ${className}`}
      disabled={disabled || loading}
      {...props}
    >
      {loading && <Loader2 size={16} className="spin" />}
      {children}
    </button>
  );
}

// ---------- Estructura ----------

/**
 * Barra de acciones de cada módulo. Los títulos y descripciones no se muestran
 * (el módulo activo ya se indica en el menú lateral); `eyebrow`, `title` y
 * `description` se conservan solo como documentación y para el título del navegador.
 */
export function PageHeader({
  title,
  actions,
}: Readonly<{
  title?: string;
  actions?: ReactNode;
}>) {
  useEffect(() => {
    if (title) document.title = `${title} · Canasta Verde ERP`;
    return () => {
      document.title = "Canasta Verde ERP";
    };
  }, [title]);
  if (!actions) return null;
  return (
    <div className="page-header">
      <div className="header-actions">{actions}</div>
    </div>
  );
}

export function Card({
  children,
  className = "",
  title,
  action,
}: Readonly<{
  children: ReactNode;
  className?: string;
  title?: ReactNode;
  action?: ReactNode;
}>) {
  return (
    <section className={`card ${className}`}>
      {(title || action) && (
        <div className="card-heading">
          {title && <h2>{title}</h2>}
          {action}
        </div>
      )}
      {children}
    </section>
  );
}

export function StatCard({
  label,
  value,
  detail,
  icon: Icon,
  tone = "yellow",
}: Readonly<{
  label: string;
  value: ReactNode;
  detail?: ReactNode;
  icon?: LucideIcon;
  tone?: "yellow" | "green" | "red" | "amber";
}>) {
  return (
    <div className={`stat-card stat-${tone}`}>
      {Icon && (
        <div className={`icon-box icon-${tone}`}>
          <Icon size={20} />
        </div>
      )}
      <div>
        <span>{label}</span>
        <strong>{value}</strong>
        {detail && <small>{detail}</small>}
      </div>
    </div>
  );
}

// ---------- Indicadores ----------

/** Badge de estado. `value` es la clave del enum (p. ej. "PENDIENTE") y `label` el texto visible. */
export function StatusBadge({ value, label }: Readonly<{ value: string; label?: string }>) {
  const tone = TONE[value] ?? "gray";
  return <span className={`status status-${tone}`}>{label ?? value}</span>;
}

/**
 * Estado Activo/Inactivo que se cambia con un clic (reemplaza los botones "Activar"/"Desactivar").
 * Sin `onToggle` se muestra como una etiqueta normal (p. ej. sin permiso o el propio usuario).
 */
const ESTADO_TOGGLE = {
  true: { value: "ACTIVO", accion: "desactivar", trabajando: "Desactivando…", clase: "is-on" },
  false: { value: "INACTIVO", accion: "activar", trabajando: "Activando…", clase: "is-off" },
};

export function StatusToggle({
  active,
  onToggle,
  activeLabel = "Activo",
  inactiveLabel = "Inactivo",
  disabled,
}: Readonly<{
  active: boolean;
  onToggle?: () => unknown;
  activeLabel?: string;
  inactiveLabel?: string;
  disabled?: boolean;
}>) {
  const [working, setWorking] = useState(false);
  const label = active ? activeLabel : inactiveLabel;
  const estado = ESTADO_TOGGLE[String(active) as "true" | "false"];
  if (!onToggle) return <StatusBadge value={estado.value} label={label} />;
  const accionar = async () => {
    setWorking(true);
    try {
      await onToggle();
    } finally {
      setWorking(false);
    }
  };
  return (
    <button
      type="button"
      role="switch"
      aria-checked={active}
      aria-label={`Estado: ${label}. Clic para ${estado.accion}`}
      title={`Clic para ${estado.accion}`}
      className={`status status-${TONE[estado.value]} status-toggle ${estado.clase}`}
      disabled={disabled || working}
      onClick={(event) => {
        event.stopPropagation();
        accionar().catch(() => undefined);
      }}
    >
      {working ? estado.trabajando : label}
    </button>
  );
}

/** Botón de acción solo con ícono; el texto queda como etiqueta accesible y tooltip. */
export function IconAction({
  label,
  icon: Icon,
  danger,
  className = "",
  ...props
}: ButtonHTMLAttributes<HTMLButtonElement> & { label: string; icon: LucideIcon; danger?: boolean }) {
  return (
    <button type="button" className={`details-button icon-only ${danger ? "danger" : ""} ${className}`} aria-label={label} title={label} {...props}>
      <Icon size={15} aria-hidden="true" />
    </button>
  );
}

export function TrendPill({ value }: Readonly<{ value: number | null | undefined }>) {
  if (value == null) return null;
  const positive = value >= 0;
  return (
    <span className={`trend ${positive ? "trend-up" : "trend-down"}`}>
      {positive ? <TrendingUp size={14} /> : <TrendingDown size={14} />}
      {Math.abs(value).toLocaleString("es-CO", { maximumFractionDigits: 1 })} %
    </span>
  );
}

// ---------- Estados de carga ----------

export function Skeleton({ className = "", height }: Readonly<{ className?: string; height?: number }>) {
  return <div className={`skeleton ${className}`} style={height ? { height } : undefined} />;
}

export function LoadingRows({ rows = 6 }: Readonly<{ rows?: number }>) {
  return (
    <div className="loading-rows">
      {Array.from({ length: rows }, (_, i) => (
        <Skeleton key={i} height={40} />
      ))}
    </div>
  );
}

export function EmptyState({ title = "No hay información", text }: Readonly<{ title?: string; text?: string }>) {
  return (
    <div className="empty-state">
      <div className="empty-icon">
        <Inbox size={26} />
      </div>
      <strong>{title}</strong>
      {text && <p>{text}</p>}
    </div>
  );
}

export function ErrorState({ error, onRetry }: Readonly<{ error: unknown; onRetry?: () => void }>) {
  return (
    <div className="empty-state error-state">
      <div className="empty-icon">
        <CircleAlert size={26} />
      </div>
      <strong>No fue posible cargar la información</strong>
      <p>{errorMessage(error)}</p>
      {onRetry && (
        <Button variant="outline" size="sm" onClick={onRetry}>
          <RefreshCcw size={15} /> Reintentar
        </Button>
      )}
    </div>
  );
}

/** Muestra carga, error o vacío; si hay datos, renderiza `children`. */
export function AsyncContent({
  loading,
  error,
  empty,
  onRetry,
  emptyTitle,
  emptyText,
  children,
}: Readonly<{
  loading: boolean;
  error: unknown;
  empty?: boolean;
  onRetry?: () => void;
  emptyTitle?: string;
  emptyText?: string;
  children: ReactNode;
}>) {
  if (loading) return <LoadingRows />;
  if (error) return <ErrorState error={error} onRetry={onRetry} />;
  if (empty) return <EmptyState title={emptyTitle} text={emptyText} />;
  return <>{children}</>;
}

// ---------- Formularios ----------

export function SearchInput({
  value,
  onChange,
  placeholder = "Buscar…",
}: Readonly<{
  value: string;
  onChange: (value: string) => void;
  placeholder?: string;
}>) {
  return (
    <label className="search-input">
      <Search size={18} />
      <input value={value} onChange={(event) => onChange(event.target.value)} placeholder={placeholder} />
      {value && (
        <button type="button" onClick={() => onChange("")} aria-label="Limpiar búsqueda">
          <X size={15} />
        </button>
      )}
    </label>
  );
}

export function FormField({
  label,
  children,
  error,
  hint,
  required,
}: Readonly<{
  label: string;
  children: ReactNode;
  error?: string;
  hint?: string;
  required?: boolean;
}>) {
  return (
    <label className={`form-field ${error ? "has-error" : ""}`}>
      <span>
        {label}
        {required && <em> *</em>}
      </span>
      {children}
      {error && <small className="field-error">{error}</small>}
      {!error && hint && <small className="field-hint">{hint}</small>}
    </label>
  );
}

export function FormError({ message }: Readonly<{ message?: string | null }>) {
  if (!message) return null;
  return (
    <div className="form-error">
      <CircleAlert size={16} /> {message}
    </div>
  );
}

// ---------- Navegación ----------

export function Tabs<T extends string>({
  value,
  onChange,
  options,
}: Readonly<{
  value: T;
  onChange: (value: T) => void;
  options: { value: T; label: string; count?: number }[];
}>) {
  return (
    <div className="tabs-line" role="tablist">
      {options.map((option) => (
        <button
          key={option.value}
          role="tab"
          aria-selected={value === option.value}
          className={value === option.value ? "active" : ""}
          onClick={() => onChange(option.value)}
        >
          {option.label}
          {option.count !== undefined && <b>{option.count}</b>}
        </button>
      ))}
    </div>
  );
}

export function Pagination({
  page,
  size,
  total,
  totalPages,
  onChange,
}: Readonly<{
  page: number;
  size: number;
  total: number;
  totalPages: number;
  onChange: (page: number) => void;
}>) {
  if (total === 0) return null;
  const start = page * size + 1;
  const end = Math.min((page + 1) * size, total);
  return (
    <div className="pagination">
      <span>
        Mostrando {number(start)}–{number(end)} de {number(total)}
      </span>
      <div>
        <button disabled={page <= 0} onClick={() => onChange(page - 1)} aria-label="Página anterior">
          <ChevronLeft size={16} />
        </button>
        <span className="page-indicator">
          {page + 1} / {Math.max(totalPages, 1)}
        </span>
        <button disabled={page + 1 >= totalPages} onClick={() => onChange(page + 1)} aria-label="Página siguiente">
          <ChevronRight size={16} />
        </button>
      </div>
    </div>
  );
}

// ---------- Superposiciones ----------

function useEscape(open: boolean, onClose: () => void) {
  useEffect(() => {
    if (!open) return;
    const handler = (event: KeyboardEvent) => event.key === "Escape" && onClose();
    window.addEventListener("keydown", handler);
    return () => window.removeEventListener("keydown", handler);
  }, [open, onClose]);
}

export function PaginacionDe({ pagina, onChange }: Readonly<{ pagina: PaginaResponse<unknown> | null; onChange: (page: number) => void }>) {
  if (!pagina) return null;
  return <Pagination page={pagina.pagina} size={pagina.tamano} total={pagina.totalElementos} totalPages={pagina.totalPaginas} onChange={onChange} />;
}

export function Modal({
  open,
  onClose,
  title,
  children,
  footer,
  wide = false,
}: Readonly<{
  open: boolean;
  onClose: () => void;
  title: string;
  children: ReactNode;
  footer?: ReactNode;
  wide?: boolean;
}>) {
  useEscape(open, onClose);
  if (!open) return null;
  return (
    <div className="modal-backdrop">
      <button type="button" className="backdrop-close" onClick={onClose} aria-label="Cerrar" tabIndex={-1} />
      <dialog open className={`modal ${wide ? "modal-wide" : ""}`} aria-modal="true" aria-label={title}>
        <div className="modal-heading">
          <h2>{title}</h2>
          <button onClick={onClose} aria-label="Cerrar">
            <X size={18} />
          </button>
        </div>
        <div className="modal-body">{children}</div>
        {footer && <div className="modal-actions">{footer}</div>}
      </dialog>
    </div>
  );
}

export function Drawer({
  open,
  onClose,
  title,
  children,
  footer,
}: Readonly<{
  open: boolean;
  onClose: () => void;
  title: string;
  children: ReactNode;
  footer?: ReactNode;
}>) {
  useEscape(open, onClose);
  if (!open) return null;
  return (
    <div className="drawer-backdrop">
      <button type="button" className="backdrop-close" onClick={onClose} aria-label="Cerrar" tabIndex={-1} />
      <dialog open className="drawer" aria-modal="true" aria-label={title}>
        <div className="modal-heading">
          <h2>{title}</h2>
          <button onClick={onClose} aria-label="Cerrar">
            <X size={18} />
          </button>
        </div>
        <div className="drawer-body">{children}</div>
        {footer && <div className="drawer-footer">{footer}</div>}
      </dialog>
    </div>
  );
}

export function ConfirmDialog({
  open,
  title,
  message,
  confirmLabel = "Confirmar",
  danger = false,
  loading = false,
  onConfirm,
  onClose,
}: Readonly<{
  open: boolean;
  title: string;
  message: ReactNode;
  confirmLabel?: string;
  danger?: boolean;
  loading?: boolean;
  onConfirm: () => void;
  onClose: () => void;
}>) {
  return (
    <Modal
      open={open}
      onClose={onClose}
      title={title}
      footer={
        <>
          <Button variant="outline" onClick={onClose} disabled={loading}>
            Volver
          </Button>
          <Button variant={danger ? "danger" : "primary"} onClick={onConfirm} loading={loading}>
            {confirmLabel}
          </Button>
        </>
      }
    >
      <div className="confirm-message">{message}</div>
    </Modal>
  );
}

/** Etiqueta obligatoria en toda respuesta de IA (RNF-11). */
export function AiLabel({ texto = "Generado por IA – requiere validación" }: Readonly<{ texto?: string | null }>) {
  return <span className="ai-label">✦ {texto || "Generado por IA – requiere validación"}</span>;
}
