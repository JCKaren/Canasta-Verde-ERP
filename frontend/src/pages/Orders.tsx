import { BellRing, Check, ClipboardList, Eye, Hand, PackageCheck, Plus, Sparkles, Trash2, XCircle } from "lucide-react";
import { useEffect, useMemo, useState, type FormEvent } from "react";
import { useSearchParams } from "react-router-dom";
import { ApiError } from "../api/client";
import { ordenesCompraApi } from "../api/ordenesCompra";
import { productosApi } from "../api/productos";
import { proveedoresApi } from "../api/proveedores";
import { SucursalSelect, useSucursalEfectiva } from "../components/selects";
import {
  AsyncContent,
  Button,
  Card,
  ConfirmDialog,
  Drawer,
  FormError,
  FormField,
  IconAction,
  Modal,
  PageHeader,
  PaginacionDe,
  StatusBadge,
  Tabs,
} from "../components/ui";
import { useAuth } from "../context/AuthContext";
import { useToast } from "../context/ToastContext";
import { useApi, useSucursales } from "../hooks/useApi";
import type { EstadoOrden, OrdenCompraResponse, OrigenOrden, ProductoResponse, SucursalResponse, UsuarioResponse } from "../types";
import { addDays, dateTime, money, number, shortDate, toIsoDate, today } from "../utils/format";
import { ESTADO_ORDEN_LABEL, ORIGEN_ORDEN_LABEL } from "../utils/labels";
import type { Permiso } from "../utils/permissions";
import { hasErrors, isInteger, type Errors, mensajeDeError } from "../utils/validation";

const PAGE_SIZE = 20;
const ESTADOS: EstadoOrden[] = ["PENDIENTE", "APROBADA", "RECIBIDA", "CANCELADA"];
const ORIGEN_ICON: Record<OrigenOrden, typeof Hand> = { MANUAL: Hand, ALERTA: BellRing, AGENTE: Sparkles };

function OrigenBadge({ origen }: Readonly<{ origen: OrigenOrden }>) {
  const Icon = ORIGEN_ICON[origen];
  return <span className="origin"><Icon size={14} />{ORIGEN_ORDEN_LABEL[origen]}</span>;
}

export default function Orders() {
  const [params, setParams] = useSearchParams();
  const [estado, setEstado] = useState<EstadoOrden | "">("");
  const [sucursal, setSucursal] = useState<number | null>(null);
  const [proveedorId, setProveedorId] = useState<number | null>(null);
  const [page, setPage] = useState(0);
  const [creating, setCreating] = useState(false);
  const selectedId = params.get("id") ? Number(params.get("id")) : null;
  const sucursalId = useSucursalEfectiva(sucursal);
  const proveedores = useApi(() => proveedoresApi.buscar({}), []);

  const list = useApi(
    () => ordenesCompraApi.buscar({ estado, sucursalId, proveedorId, page, size: PAGE_SIZE, sort: "fechaCreacion,desc" }),
    [estado, sucursalId, proveedorId, page],
  );
  // Contadores de cada pestaña (totalElementos de cada estado).
  const counts = useApi(
    async () => {
      const results = await Promise.all(
        ["", ...ESTADOS].map((e) => ordenesCompraApi.buscar({ estado: e as EstadoOrden | "", sucursalId, proveedorId, size: 1 })),
      );
      return Object.fromEntries(results.map((r, i) => [i === 0 ? "" : ESTADOS[i - 1], r.totalElementos]));
    },
    [sucursalId, proveedorId, list.data],
  );

  function openDetail(id: number | null) {
    const next = new URLSearchParams(params);
    if (id == null) next.delete("id");
    else next.set("id", String(id));
    setParams(next, { replace: true });
  }

  function refresh() {
    list.reload();
  }

  return (
    <div>
      <PageHeader
        title="Órdenes de compra"
      />
      <div className="tabs-row">
      <Tabs
        value={estado}
        onChange={(value) => { setEstado(value); setPage(0); }}
        options={[
          { value: "" as EstadoOrden | "", label: "Todas", count: counts.data?.[""] },
          ...ESTADOS.map((e) => ({ value: e, label: `${ESTADO_ORDEN_LABEL[e]}s`, count: counts.data?.[e] })),
        ]}
      />
        <Button onClick={() => setCreating(true)}><Plus size={16} /> Nueva orden</Button>
      </div>
      <Card className="list-card">
        <div className="list-toolbar">
          <SucursalSelect value={sucursal} onChange={(v) => { setSucursal(v); setPage(0); }} />
          <select value={proveedorId ?? ""} onChange={(e) => { setProveedorId(e.target.value ? Number(e.target.value) : null); setPage(0); }} aria-label="Proveedor">
            <option value="">Todos los proveedores</option>
            {(proveedores.data ?? []).map((p) => <option key={p.id} value={p.id}>{p.razonSocial}</option>)}
          </select>
        </div>
        <AsyncContent loading={list.loading} error={list.error} onRetry={list.reload} empty={!list.data?.contenido.length} emptyTitle="No hay órdenes" emptyText="No se encontraron órdenes de compra con estos filtros.">
          <div className="table-scroll">
            <table className="data-table">
              <thead>
                <tr><th>N.º</th><th>Proveedor</th><th>Sucursal</th><th>Origen</th><th>Creada</th><th>Esperada</th><th className="num">Total</th><th>Estado</th><th /></tr>
              </thead>
              <tbody>
                {list.data?.contenido.map((o) => (
                  <tr key={o.id}>
                    <td><strong>OC-{o.id}</strong></td>
                    <td>{o.proveedor}</td>
                    <td>{o.sucursal.replace("Canasta Verde ", "")}</td>
                    <td><OrigenBadge origen={o.origen} /></td>
                    <td className="date-cell">{dateTime(o.fechaCreacion)}</td>
                    <td className="date-cell">{shortDate(o.fechaEsperada)}</td>
                    <td className="amount">{money(o.total)}</td>
                    <td><StatusBadge value={o.estado} label={ESTADO_ORDEN_LABEL[o.estado]} /></td>
                    <td className="row-actions"><IconAction label={`Ver detalle de la orden OC-${o.id}`} icon={Eye} onClick={() => openDetail(o.id)} /></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </AsyncContent>
        <PaginacionDe pagina={list.data} onChange={setPage} />
      </Card>

      <OrderDetail id={selectedId} onClose={() => openDetail(null)} onChanged={refresh} />
      <NewOrderModal open={creating} onClose={() => setCreating(false)} onCreated={(id) => { setCreating(false); refresh(); openDetail(id); }} />
    </div>
  );
}

// ---------- Detalle con acciones de estado (RF-10, RF-11) ----------

function Timeline({ orden }: Readonly<{ orden: OrdenCompraResponse }>) {
  const pasos: EstadoOrden[] = ["PENDIENTE", "APROBADA", "RECIBIDA"];
  const actual = pasos.indexOf(orden.estado);
  return (
    <div className="timeline">
      {pasos.map((paso, index) => {
        const done = orden.estado !== "CANCELADA" && index <= actual;
        return (
          <div key={paso} className={`timeline-step ${done ? "done" : ""} ${index === actual ? "current" : ""}`}>
            <span>{done ? <Check size={14} /> : index + 1}</span>
            <small>{ESTADO_ORDEN_LABEL[paso]}</small>
          </div>
        );
      })}
      {orden.estado === "CANCELADA" && <div className="timeline-step cancelled"><span><XCircle size={14} /></span><small>Cancelada</small></div>}
    </div>
  );
}

type Accion = "aprobar" | "recibir" | "cancelar";

const ACCIONES: Record<Accion, { titulo: string; confirmar: string; exito: (id: number) => string }> = {
  aprobar: { titulo: "Aprobar orden", confirmar: "Aprobar", exito: (id) => `Orden OC-${id} aprobada` },
  recibir: { titulo: "Recibir orden", confirmar: "Confirmar recepción", exito: (id) => `Orden OC-${id} recibida: el inventario se actualizó` },
  cancelar: { titulo: "Cancelar orden", confirmar: "Cancelar orden", exito: (id) => `Orden OC-${id} cancelada` },
};

function ejecutarAccion(accion: Accion, id: number, fechaRecepcion: string) {
  if (accion === "aprobar") return ordenesCompraApi.aprobar(id);
  if (accion === "recibir") return ordenesCompraApi.recibir(id, fechaRecepcion || null);
  return ordenesCompraApi.cancelar(id);
}

function OrderDetail({ id, onClose, onChanged }: Readonly<{ id: number | null; onClose: () => void; onChanged: () => void }>) {
  const { can } = useAuth();
  const toast = useToast();
  const detail = useApi(() => ordenesCompraApi.obtener(id!), [id], id != null);
  const [accion, setAccion] = useState<Accion | null>(null);
  const [fechaRecepcion, setFechaRecepcion] = useState(today());
  const [working, setWorking] = useState(false);
  const orden = detail.data;

  async function ejecutar() {
    if (!orden || !accion) return;
    if (accion === "recibir" && fechaRecepcion > today()) {
      toast.error("La fecha de recepción no puede estar en el futuro");
      return;
    }
    setWorking(true);
    try {
      const result = await ejecutarAccion(accion, orden.id, fechaRecepcion);
      detail.setData(result);
      toast.success(ACCIONES[accion].exito(result.id));
      setAccion(null);
      onChanged();
    } catch (error) {
      toast.error(error);
    } finally {
      setWorking(false);
    }
  }

  function elegir(siguiente: Accion) {
    if (siguiente === "recibir") setFechaRecepcion(today());
    setAccion(siguiente);
  }

  const disponibles = orden ? accionesPermitidas(orden.estado, can) : [];
  const dialogo = ACCIONES[accion ?? "cancelar"];

  return (
    <>
      <Drawer
        open={id != null}
        onClose={onClose}
        title={`Orden de compra OC-${id ?? ""}`}
        footer={disponibles.length ? <BotonesAccion acciones={disponibles} onElegir={elegir} /> : undefined}
      >
        <AsyncContent loading={detail.loading} error={detail.error} onRetry={detail.reload}>
          {orden && <DetalleOrden orden={orden} />}
        </AsyncContent>
      </Drawer>

      <ConfirmDialog
        open={accion != null}
        onClose={() => setAccion(null)}
        onConfirm={ejecutar}
        loading={working}
        danger={accion === "cancelar"}
        title={dialogo.titulo}
        confirmLabel={dialogo.confirmar}
        message={<MensajeAccion accion={accion} orden={orden} fechaRecepcion={fechaRecepcion} onFecha={setFechaRecepcion} />}
      />
    </>
  );
}

function accionesPermitidas(estado: EstadoOrden, can: (permiso: Permiso) => boolean): Accion[] {
  const abierta = estado === "PENDIENTE" || estado === "APROBADA";
  const permitidas: Accion[] = [];
  if (abierta && can("abastecimiento")) permitidas.push("cancelar");
  if (estado === "PENDIENTE" && can("aprobarOrdenes")) permitidas.push("aprobar");
  if (estado === "APROBADA" && can("recibirOrdenes")) permitidas.push("recibir");
  return permitidas;
}

const BOTON_ACCION: Record<Accion, { texto: string; icono: typeof Check; variante?: "danger" }> = {
  cancelar: { texto: "Cancelar", icono: XCircle, variante: "danger" },
  aprobar: { texto: "Aprobar", icono: Check },
  recibir: { texto: "Recibir", icono: PackageCheck },
};

function BotonesAccion({ acciones, onElegir }: Readonly<{ acciones: Accion[]; onElegir: (accion: Accion) => void }>) {
  return (
    <>
      {acciones.map((a) => {
        const { texto, icono: Icono, variante } = BOTON_ACCION[a];
        return <Button key={a} variant={variante} onClick={() => onElegir(a)}><Icono size={16} /> {texto}</Button>;
      })}
    </>
  );
}

function EntregaBadge({ aTiempo }: Readonly<{ aTiempo?: boolean | null }>) {
  if (aTiempo) return <StatusBadge value="CUMPLE" label="Entregada a tiempo" />;
  return <StatusBadge value="NO_CUMPLE" label="Entregada con retraso" />;
}

function DetalleOrden({ orden }: Readonly<{ orden: OrdenCompraResponse }>) {
  return (
            <div className="order-detail">
              <Timeline orden={orden} />
              <div className="receipt-total">
                <div><span>Total</span><strong>{money(orden.total)}</strong></div>
                <StatusBadge value={orden.estado} label={ESTADO_ORDEN_LABEL[orden.estado]} />
              </div>
              <div className="detail-grid">
                <div><span>Proveedor</span><b>{orden.proveedor}</b></div>
                <div><span>Sucursal</span><b>{orden.sucursal}</b></div>
                <div><span>Origen</span><b><OrigenBadge origen={orden.origen} /></b></div>
                <div><span>Creada</span><b>{dateTime(orden.fechaCreacion)}</b></div>
                <div><span>Creada por</span><b>{orden.creadaPor}</b></div>
                <div><span>Aprobada por</span><b>{orden.aprobadaPor ?? "—"}</b></div>
                <div><span>Fecha esperada</span><b>{shortDate(orden.fechaEsperada)}</b></div>
                <div><span>Fecha de recepción</span><b>{shortDate(orden.fechaRecepcion)}</b></div>
              </div>
              {orden.estado === "RECIBIDA" && <EntregaBadge aTiempo={orden.entregadaATiempo} />}
              {orden.origen === "AGENTE" && orden.estado === "PENDIENTE" && (
                <p className="field-hint">Borrador generado por el agente de IA: requiere aprobación humana.</p>
              )}
              <h3 className="section-title">Productos</h3>
              <table className="data-table compact">
                <thead><tr><th>Producto</th><th className="num">Cant.</th><th className="num">Costo</th><th className="num">Subtotal</th></tr></thead>
                <tbody>
                  {orden.detalles.map((d) => (
                    <tr key={d.productoId}>
                      <td><strong>{d.producto}</strong><br /><code>{d.codigo}</code></td>
                      <td className="num">{number(d.cantidad)}</td>
                      <td className="num">{money(d.costoUnitario)}</td>
                      <td className="amount">{money(d.subtotal)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
  );
}

// ---------- Nueva orden manual (RF-09) ----------

type Linea = { uid: number; productoId: string; cantidad: string };

let ultimaLinea = 0;
function nuevaLinea(): Linea {
  ultimaLinea += 1;
  return { uid: ultimaLinea, productoId: "", cantidad: "1" };
}

function MensajeAccion({
  accion,
  orden,
  fechaRecepcion,
  onFecha,
}: Readonly<{ accion: Accion | null; orden?: OrdenCompraResponse | null; fechaRecepcion: string; onFecha: (fecha: string) => void }>) {
  if (accion === "recibir") {
    return (
      <>
        <p>Las cantidades de la orden se sumarán al inventario de <b>{orden?.sucursal}</b>.</p>
        <FormField label="Fecha de recepción" hint="Hoy o una fecha pasada.">
          <input type="date" value={fechaRecepcion} max={today()} onChange={(e) => onFecha(e.target.value)} />
        </FormField>
      </>
    );
  }
  if (accion === "aprobar") {
    return <p>¿Aprobar la orden <b>OC-{orden?.id}</b> por <b>{money(orden?.total)}</b> a {orden?.proveedor}?</p>;
  }
  return <p>¿Cancelar la orden <b>OC-{orden?.id}</b>? Esta acción no se puede deshacer.</p>;
}

function validarLineas(lineas: Linea[]): Errors {
  const next: Errors = {};
  const validas = lineas.filter((l) => l.productoId);
  lineas.forEach((l, i) => {
    if (l.productoId && !isInteger(l.cantidad, 1, 10000)) next[`items[${i}].cantidad`] = "Entero entre 1 y 10.000";
  });
  if (!validas.length) next.items = "La orden debe tener al menos un producto";
  else if (new Set(validas.map((l) => l.productoId)).size !== validas.length) next.items = "Hay productos repetidos: sume las cantidades en una sola línea";
  return next;
}

function validarOrden(cabecera: { proveedorId: string; sucursalId: string; fechaEsperada: string }, lineas: Linea[]): Errors {
  const next = validarLineas(lineas);
  if (!cabecera.proveedorId) next.proveedorId = "El proveedor es obligatorio";
  if (!cabecera.sucursalId) next.sucursalId = "La sucursal es obligatoria";
  if (cabecera.fechaEsperada && cabecera.fechaEsperada < today()) next.fechaEsperada = "La fecha esperada no puede estar en el pasado";
  return next;
}

function subtotalLinea(costo: Map<string, number>, linea: Linea) {
  return (costo.get(linea.productoId) ?? 0) * (Number(linea.cantidad) || 0);
}

function LineasOrden({
  lineas,
  onChange,
  productos,
  costo,
  errors,
}: Readonly<{ lineas: Linea[]; onChange: (lineas: Linea[]) => void; productos: ProductoResponse[]; costo: Map<string, number>; errors: Errors }>) {
  function editar(index: number, cambios: Partial<Linea>) {
    onChange(lineas.map((l, i) => (i === index ? { ...l, ...cambios } : l)));
  }
  return (
    <div className="order-lines">
      {lineas.map((linea, index) => {
        const error = errors[`items[${index}].cantidad`];
        return (
          <div className="order-line" key={linea.uid}>
            <select value={linea.productoId} onChange={(e) => editar(index, { productoId: e.target.value })} aria-label="Producto">
              <option value="">Seleccione un producto</option>
              {productos.map((p) => <option key={p.id} value={p.id}>{p.codigo} · {p.nombre}</option>)}
            </select>
            <div>
              <input value={linea.cantidad} inputMode="numeric" onChange={(e) => editar(index, { cantidad: e.target.value })} aria-label="Cantidad" />
              {error && <small className="field-error">{error}</small>}
            </div>
            <span className="amount">{money(subtotalLinea(costo, linea))}</span>
            <button type="button" className="icon-button" disabled={lineas.length === 1} onClick={() => onChange(lineas.filter((_, i) => i !== index))} aria-label="Quitar línea"><Trash2 size={16} /></button>
          </div>
        );
      })}
      <Button variant="ghost" size="sm" disabled={lineas.length >= 100} onClick={() => onChange([...lineas, nuevaLinea()])}><Plus size={15} /> Agregar producto</Button>
    </div>
  );
}

function OpcionesSucursal({ restringido, user, sucursales }: Readonly<{ restringido: boolean; user: UsuarioResponse | null; sucursales: SucursalResponse[] }>) {
  if (restringido) return <option value={user?.sucursalId ?? ""}>{user?.sucursal}</option>;
  return <>{sucursales.map((s) => <option key={s.id} value={s.id}>{s.nombre}</option>)}</>;
}

function NewOrderModal({ open, onClose, onCreated }: Readonly<{ open: boolean; onClose: () => void; onCreated: (id: number) => void }>) {
  const toast = useToast();
  const { user, restringido } = useAuth();
  const sucursales = useSucursales(true);
  const proveedores = useApi(() => proveedoresApi.buscar({ activo: true }), [], open);
  const [proveedorId, setProveedorId] = useState("");
  const [sucursalId, setSucursalId] = useState("");
  const [fechaEsperada, setFechaEsperada] = useState("");
  const [lineas, setLineas] = useState<Linea[]>(() => [nuevaLinea()]);
  const [errors, setErrors] = useState<Errors>({});
  const [formError, setFormError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);
  const productos = useApi(() => productosApi.buscar({ proveedorId: Number(proveedorId), activo: true }), [proveedorId], open && !!proveedorId);
  const proveedor = proveedores.data?.find((p) => String(p.id) === proveedorId);

  useEffect(() => {
    if (!open) return;
    setProveedorId("");
    setSucursalId(restringido ? String(user?.sucursalId ?? "") : "");
    setFechaEsperada("");
    setLineas([nuevaLinea()]);
    setErrors({});
    setFormError(null);
  }, [open, restringido, user]);

  // Los productos dependen del proveedor: al cambiarlo se reinician las líneas.
  function changeProveedor(value: string) {
    setProveedorId(value);
    setLineas([nuevaLinea()]);
    const p = proveedores.data?.find((x) => String(x.id) === value);
    setFechaEsperada(p ? toIsoDate(addDays(new Date(), p.tiempoEntregaDias)) : "");
  }

  const costo = useMemo(() => new Map((productos.data ?? []).map((p) => [String(p.id), p.costoUnitario])), [productos.data]);
  const total = lineas.reduce((sum, l) => sum + subtotalLinea(costo, l), 0);

  async function submit(event: FormEvent) {
    event.preventDefault();
    const validas = lineas.filter((l) => l.productoId);
    const next = validarOrden({ proveedorId, sucursalId, fechaEsperada }, lineas);
    setErrors(next);
    if (hasErrors(next)) return;
    setSaving(true);
    setFormError(null);
    try {
      const orden = await ordenesCompraApi.crear({
        proveedorId: Number(proveedorId),
        sucursalId: Number(sucursalId),
        fechaEsperada: fechaEsperada || null,
        items: validas.map((l) => ({ productoId: Number(l.productoId), cantidad: Number(l.cantidad) })),
      });
      toast.success(`Orden OC-${orden.id} creada en estado pendiente`);
      onCreated(orden.id);
    } catch (err) {
      if (err instanceof ApiError) setErrors(err.fieldErrors());
      setFormError(mensajeDeError(err, "No fue posible crear la orden"));
    } finally {
      setSaving(false);
    }
  }

  return (
    <Modal open={open} onClose={onClose} title="Nueva orden de compra" wide>
      <form onSubmit={submit} noValidate>
        <div className="form-grid form-grid-3">
          <FormField label="Proveedor" required error={errors.proveedorId}>
            <select value={proveedorId} onChange={(e) => changeProveedor(e.target.value)}>
              <option value="">Seleccione un proveedor</option>
              {(proveedores.data ?? []).map((p) => <option key={p.id} value={p.id}>{p.razonSocial}</option>)}
            </select>
          </FormField>
          <FormField label="Sucursal" required error={errors.sucursalId}>
            <select value={sucursalId} disabled={restringido} onChange={(e) => setSucursalId(e.target.value)}>
              <option value="">Seleccione una sucursal</option>
              <OpcionesSucursal restringido={restringido} user={user} sucursales={sucursales} />
            </select>
          </FormField>
          <FormField label="Fecha esperada" error={errors.fechaEsperada} hint={proveedor ? `Entrega habitual: ${proveedor.tiempoEntregaDias} días` : undefined}>
            <input type="date" value={fechaEsperada} min={today()} onChange={(e) => setFechaEsperada(e.target.value)} />
          </FormField>
        </div>

        <h3 className="section-title">Productos {proveedor && <small>de {proveedor.razonSocial}</small>}</h3>
        {!proveedorId ? (
          <p className="field-hint">Seleccione primero el proveedor: solo se pueden pedir productos que él suministra.</p>
        ) : (
          <LineasOrden lineas={lineas} onChange={setLineas} productos={productos.data ?? []} costo={costo} errors={errors} />
        )}
        {errors.items && <p className="field-error">{errors.items}</p>}
        <div className="margin-preview"><span>Total estimado (costo unitario actual)</span><strong>{money(total)}</strong></div>
        <FormError message={formError} />
        <div className="modal-actions">
          <Button variant="outline" onClick={onClose} disabled={saving}>Cancelar</Button>
          <Button type="submit" loading={saving}><ClipboardList size={16} /> Crear orden</Button>
        </div>
      </form>
    </Modal>
  );
}
