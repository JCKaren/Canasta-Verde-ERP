import { Download, MoreVertical, Pencil, Plus } from "lucide-react";
import { useEffect, useMemo, useRef, useState, type FormEvent } from "react";
import { useSearchParams } from "react-router-dom";
import { ApiError } from "../api/client";
import { dashboardApi } from "../api/dashboard";
import { inventariosApi } from "../api/inventarios";
import { productosApi } from "../api/productos";
import { CategoriaSelect, SucursalSelect, useSucursalEfectiva } from "../components/selects";
import { AsyncContent, Button, Card, FormError, FormField, IconAction, Modal, PageHeader, SearchInput, StatCard, StatusBadge } from "../components/ui";
import { useAuth } from "../context/AuthContext";
import { useToast } from "../context/ToastContext";
import { useApi, useDebounced, useSucursales } from "../hooks/useApi";
import type { InventarioResponse } from "../types";
import { downloadCsv } from "../utils/csv";
import { dateTime, number, today } from "../utils/format";
import { hasErrors, isInteger, type Errors } from "../utils/validation";

function estadoDe(item: InventarioResponse) {
  if (item.agotado) return { value: "AGOTADO", label: "Agotado", bar: "out" };
  if (item.bajoMinimo) return { value: "BAJO_MINIMO", label: "Bajo mínimo", bar: "low" };
  return { value: "NORMAL", label: "Normal", bar: "" };
}

/**
 * Filtro de baja rotación. Llega desde el KPI del dashboard (/inventario?rotacion=1,2,3&sucursal=4)
 * o se activa desde el menú de filtros, que consulta el mismo KPI para la sucursal elegida.
 */
function useFiltroRotacion() {
  const [params, setParams] = useSearchParams();
  const ids = useMemo(() => {
    const raw = params.get("rotacion");
    if (raw == null) return null;
    return new Set(raw.split(",").map(Number).filter((n) => Number.isInteger(n) && n > 0));
  }, [params]);
  const sucursalInicial = Number(params.get("sucursal")) || null;
  const quitar = () => setParams({}, { replace: true });
  const aplicar = (productos: number[], sucursalId: number | null) => {
    const next = new URLSearchParams({ rotacion: productos.join(",") });
    if (sucursalId) next.set("sucursal", String(sucursalId));
    setParams(next, { replace: true });
  };
  return { ids, sucursalInicial, quitar, aplicar };
}

/** Menú de tres puntos con filtros que se marcan o desmarcan. */
function FiltrosMenu({ opciones }: { opciones: { label: string; checked: boolean; disabled?: boolean; onChange: (value: boolean) => void }[] }) {
  const [open, setOpen] = useState(false);
  const ref = useRef<HTMLDivElement>(null);
  const activos = opciones.filter((o) => o.checked).length;

  useEffect(() => {
    if (!open) return;
    const close = (event: MouseEvent) => {
      if (ref.current && !ref.current.contains(event.target as Node)) setOpen(false);
    };
    const escape = (event: KeyboardEvent) => event.key === "Escape" && setOpen(false);
    document.addEventListener("mousedown", close);
    document.addEventListener("keydown", escape);
    return () => {
      document.removeEventListener("mousedown", close);
      document.removeEventListener("keydown", escape);
    };
  }, [open]);

  return (
    <div className="filter-menu" ref={ref}>
      <button
        className={`icon-button ${activos ? "has-active" : ""}`}
        onClick={() => setOpen((value) => !value)}
        aria-label="Más filtros"
        aria-expanded={open}
        title="Más filtros"
      >
        <MoreVertical size={16} />
        {activos > 0 && <b>{activos}</b>}
      </button>
      {open && (
        <div className="filter-menu-panel" role="menu">
          {opciones.map((o) => (
            <label key={o.label} className={`switch-label ${o.disabled ? "is-disabled" : ""}`} role="menuitemcheckbox" aria-checked={o.checked}>
              <input type="checkbox" checked={o.checked} disabled={o.disabled} onChange={(e) => o.onChange(e.target.checked)} />
              {o.label}
            </label>
          ))}
        </div>
      )}
    </div>
  );
}

export default function Inventory() {
  const { can } = useAuth();
  const rotacion = useFiltroRotacion();
  const [sucursal, setSucursal] = useState<number | null>(rotacion.sucursalInicial);
  const [categoriaId, setCategoriaId] = useState<number | null>(null);
  const [soloBajoMinimo, setSoloBajoMinimo] = useState(false);
  const [texto, setTexto] = useState("");
  const [editing, setEditing] = useState<InventarioResponse | null>(null);
  const [registering, setRegistering] = useState(false);
  const sucursalId = useSucursalEfectiva(sucursal);
  const debounced = useDebounced(texto);
  const toast = useToast();
  const [cargandoRotacion, setCargandoRotacion] = useState(false);

  async function toggleRotacion(activar: boolean) {
    if (!activar) return rotacion.quitar();
    setCargandoRotacion(true);
    try {
      // Mismo cálculo que el KPI-4 del dashboard (periodo por defecto) para la sucursal elegida.
      const kpis = await dashboardApi.kpis({ sucursalId });
      const kpi = kpis.find((k) => k.codigo === "KPI-4");
      const productos: { productoId: number }[] = kpi?.detalle.productos ?? [];
      rotacion.aplicar(productos.map((p) => p.productoId), sucursalId ?? null);
      if (!productos.length) toast.success("No hay productos de baja rotación");
    } catch (error) {
      toast.error(error);
    } finally {
      setCargandoRotacion(false);
    }
  }

  const list = useApi(
    () => inventariosApi.buscar({ sucursalId, categoriaId, soloBajoMinimo, texto: debounced }),
    [sucursalId, categoriaId, soloBajoMinimo, debounced],
  );
  const rows = useMemo(
    () => (list.data ?? []).filter((r) => !rotacion.ids || rotacion.ids.has(r.productoId)),
    [list.data, rotacion.ids],
  );
  const resumen = useMemo(
    () => ({ total: rows.length, bajo: rows.filter((r) => r.bajoMinimo && !r.agotado).length, agotados: rows.filter((r) => r.agotado).length }),
    [rows],
  );

  function exportar() {
    const nombre = rotacion.ids ? "reporte_baja_rotacion" : soloBajoMinimo ? "reporte_inventario_critico" : "reporte_inventario";
    downloadCsv(`${nombre}_${today()}`, [
      ["Código", "Producto", "Categoría", "Sucursal", "Stock actual", "Stock mínimo", "Estado", "Actualizado"],
      ...rows.map((r) => [r.codigo, r.producto, r.categoria, r.sucursal, r.stockActual, r.stockMinimo, estadoDe(r).label, r.fechaActualizacion]),
    ]);
  }

  return (
    <div>
      <PageHeader
      />
      <div className="stats-grid inventory-stats">
        <StatCard label="Registros de inventario" value={number(resumen.total)} />
        <StatCard label="Bajo el mínimo" value={number(resumen.bajo)} tone="amber" />
        <StatCard label="Agotados" value={number(resumen.agotados)} tone="red" />
        <div className="stats-actions">
          <Button variant="secondary" onClick={exportar} disabled={!rows.length}>
            <Download size={16} /> {soloBajoMinimo ? "Exportar inventario crítico" : "Exportar CSV"}
          </Button>
          {can("gestionarInventario") && (
            <Button onClick={() => setRegistering(true)}>
              <Plus size={16} /> Registrar producto
            </Button>
          )}
        </div>
      </div>
      <Card className="list-card">
        <div className="list-toolbar">
          <SearchInput value={texto} onChange={setTexto} placeholder="Buscar por producto o código…" />
          <SucursalSelect value={sucursal} onChange={setSucursal} />
          <CategoriaSelect value={categoriaId} onChange={setCategoriaId} />
          <FiltrosMenu
            opciones={[
              { label: "Solo bajo mínimo", checked: soloBajoMinimo, onChange: setSoloBajoMinimo },
              { label: cargandoRotacion ? "Baja rotación…" : "Baja rotación", checked: !!rotacion.ids, disabled: cargandoRotacion, onChange: toggleRotacion },
            ]}
          />
        </div>
        <AsyncContent loading={list.loading} error={list.error} onRetry={list.reload} empty={!rows.length} emptyTitle="Sin registros" emptyText="No hay inventario que coincida con los filtros.">
          <div className="table-scroll">
            <table className="data-table">
              <thead>
                <tr><th>Código</th><th>Producto</th><th>Categoría</th><th>Sucursal</th><th>Stock actual</th><th className="num">Mínimo</th><th>Estado</th><th>Actualizado</th>{can("gestionarInventario") && <th />}</tr>
              </thead>
              <tbody>
                {rows.map((item) => {
                  const estado = estadoDe(item);
                  const ratio = item.stockMinimo > 0 ? Math.min(item.stockActual / (item.stockMinimo * 2), 1) : 1;
                  return (
                    <tr key={item.id}>
                      <td><code>{item.codigo}</code></td>
                      <td><strong>{item.producto}</strong></td>
                      <td>{item.categoria}</td>
                      <td>{item.sucursal.replace("Canasta Verde ", "")}</td>
                      <td>
                        <div className="stock-cell">
                          <b>{number(item.stockActual)}</b>
                          <span className={`stock-bar ${estado.bar}`}><i style={{ width: `${ratio * 100}%` }} /></span>
                        </div>
                      </td>
                      <td className="num">{number(item.stockMinimo)}</td>
                      <td><StatusBadge value={estado.value} label={estado.label} /></td>
                      <td className="muted date-cell">{dateTime(item.fechaActualizacion)}</td>
                      {can("gestionarInventario") && (
                        <td className="row-actions"><IconAction label={`Editar stock mínimo de ${item.producto}`} icon={Pencil} onClick={() => setEditing(item)} /></td>
                      )}
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        </AsyncContent>
      </Card>

      <StockMinimoModal item={editing} onClose={() => setEditing(null)} onSaved={() => { setEditing(null); list.reload(); }} />
      <RegistrarModal open={registering} onClose={() => setRegistering(false)} onSaved={() => { setRegistering(false); list.reload(); }} />
    </div>
  );
}

function StockMinimoModal({ item, onClose, onSaved }: { item: InventarioResponse | null; onClose: () => void; onSaved: () => void }) {
  const toast = useToast();
  const [value, setValue] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    setValue(item ? String(item.stockMinimo) : "");
    setError(null);
  }, [item]);

  async function submit(event: FormEvent) {
    event.preventDefault();
    if (!item) return;
    if (!isInteger(value, 0, 100000)) return setError("El stock mínimo debe ser un entero entre 0 y 100.000");
    setSaving(true);
    try {
      await inventariosApi.configurarStockMinimo(item.id, Number(value));
      toast.success("Stock mínimo actualizado");
      onSaved();
    } catch (err) {
      setError(err instanceof Error ? err.message : "No fue posible guardar");
    } finally {
      setSaving(false);
    }
  }

  return (
    <Modal open={Boolean(item)} onClose={onClose} title="Configurar stock mínimo">
      {item && (
        <form onSubmit={submit} noValidate>
          <p className="modal-intro"><b>{item.producto}</b> · {item.sucursal}<br />Stock actual: {number(item.stockActual)}</p>
          <FormField label="Stock mínimo" required error={error ?? undefined} hint="Si el stock queda por debajo de este valor se genera una alerta de reposición.">
            <input value={value} inputMode="numeric" onChange={(e) => setValue(e.target.value)} autoFocus />
          </FormField>
          <div className="modal-actions">
            <Button variant="outline" onClick={onClose} disabled={saving}>Cancelar</Button>
            <Button type="submit" loading={saving}>Guardar</Button>
          </div>
        </form>
      )}
    </Modal>
  );
}

function RegistrarModal({ open, onClose, onSaved }: { open: boolean; onClose: () => void; onSaved: () => void }) {
  const toast = useToast();
  const { user, restringido } = useAuth();
  const sucursales = useSucursales(true);
  const productos = useApi(() => productosApi.buscar({ activo: true }), [], open);
  const [form, setForm] = useState({ productoId: "", sucursalId: "", stockInicial: "0", stockMinimo: "0" });
  const [errors, setErrors] = useState<Errors>({});
  const [formError, setFormError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (!open) return;
    setForm({ productoId: "", sucursalId: restringido ? String(user?.sucursalId ?? "") : "", stockInicial: "0", stockMinimo: "0" });
    setErrors({});
    setFormError(null);
  }, [open, restringido, user]);

  async function submit(event: FormEvent) {
    event.preventDefault();
    const next: Errors = {};
    if (!form.productoId) next.productoId = "El producto es obligatorio";
    if (!form.sucursalId) next.sucursalId = "La sucursal es obligatoria";
    if (!isInteger(form.stockInicial, 0, 100000)) next.stockInicial = "Debe ser un entero entre 0 y 100.000";
    if (!isInteger(form.stockMinimo, 0, 100000)) next.stockMinimo = "Debe ser un entero entre 0 y 100.000";
    setErrors(next);
    if (hasErrors(next)) return;
    setSaving(true);
    setFormError(null);
    try {
      await inventariosApi.registrar({
        productoId: Number(form.productoId),
        sucursalId: Number(form.sucursalId),
        stockInicial: Number(form.stockInicial),
        stockMinimo: Number(form.stockMinimo),
      });
      toast.success("Producto registrado en el inventario de la sucursal");
      onSaved();
    } catch (err) {
      if (err instanceof ApiError) setErrors(err.fieldErrors());
      setFormError(err instanceof Error ? err.message : "No fue posible registrar");
    } finally {
      setSaving(false);
    }
  }

  return (
    <Modal open={open} onClose={onClose} title="Registrar producto en sucursal">
      <form onSubmit={submit} noValidate>
        <div className="form-grid">
          <FormField label="Producto" required error={errors.productoId}>
            <select value={form.productoId} onChange={(e) => setForm({ ...form, productoId: e.target.value })}>
              <option value="">Seleccione un producto</option>
              {(productos.data ?? []).map((p) => <option key={p.id} value={p.id}>{p.codigo} · {p.nombre}</option>)}
            </select>
          </FormField>
          <FormField label="Sucursal" required error={errors.sucursalId}>
            <select value={form.sucursalId} disabled={restringido} onChange={(e) => setForm({ ...form, sucursalId: e.target.value })}>
              <option value="">Seleccione una sucursal</option>
              {restringido ? <option value={user?.sucursalId ?? ""}>{user?.sucursal}</option> : sucursales.map((s) => <option key={s.id} value={s.id}>{s.nombre}</option>)}
            </select>
          </FormField>
          <FormField label="Stock inicial" required error={errors.stockInicial}>
            <input value={form.stockInicial} inputMode="numeric" onChange={(e) => setForm({ ...form, stockInicial: e.target.value })} />
          </FormField>
          <FormField label="Stock mínimo" required error={errors.stockMinimo}>
            <input value={form.stockMinimo} inputMode="numeric" onChange={(e) => setForm({ ...form, stockMinimo: e.target.value })} />
          </FormField>
        </div>
        <FormError message={formError} />
        <div className="modal-actions">
          <Button variant="outline" onClick={onClose} disabled={saving}>Cancelar</Button>
          <Button type="submit" loading={saving}>Registrar</Button>
        </div>
      </form>
    </Modal>
  );
}
