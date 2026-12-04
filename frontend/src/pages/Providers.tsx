import { Clock3, Grid2X2, List, Mail, Pencil, Phone, Plus, UserRound } from "lucide-react";
import { useEffect, useState, type FormEvent } from "react";
import { ApiError } from "../api/client";
import { proveedoresApi } from "../api/proveedores";
import { AsyncContent, Button, Card, FormError, FormField, Modal, PageHeader, SearchInput, StatusToggle } from "../components/ui";
import { useAuth } from "../context/AuthContext";
import { useToast } from "../context/ToastContext";
import { useApi, useDebounced } from "../hooks/useApi";
import type { ProveedorResponse } from "../types";
import { initials } from "../utils/format";
import { hasErrors, isEmail, isInteger, isNit, isPhone, optional, type Errors, mensajeDeError } from "../utils/validation";

export default function Providers() {
  const { can } = useAuth();
  const toast = useToast();
  const editable = can("gestionarCatalogo");
  const [grid, setGrid] = useState(true);
  const [texto, setTexto] = useState("");
  const [activo, setActivo] = useState<"" | "true" | "false">("true");
  const [modal, setModal] = useState<{ open: boolean; proveedor: ProveedorResponse | null }>({ open: false, proveedor: null });
  const debounced = useDebounced(texto);
  const list = useApi(() => proveedoresApi.buscar({ texto: debounced, activo: activo === "" ? null : activo === "true" }), [debounced, activo]);

  async function toggle(p: ProveedorResponse) {
    try {
      await (p.activo ? proveedoresApi.desactivar(p.id) : proveedoresApi.activar(p.id));
      toast.success(`Proveedor ${p.activo ? "desactivado" : "activado"}`);
      list.reload();
    } catch (error) {
      toast.error(error);
    }
  }

  return (
    <div>
      <PageHeader
        title="Proveedores"
      />
      <div className="provider-toolbar">
        <SearchInput value={texto} onChange={setTexto} placeholder="Buscar por razón social o NIT…" />
        <select value={activo} onChange={(e) => setActivo(e.target.value as "" | "true" | "false")} aria-label="Estado">
          <option value="true">Activos</option>
          <option value="false">Inactivos</option>
          <option value="">Todos</option>
        </select>
        <div className="toolbar-actions">
          <div className="view-toggle">
            <button className={grid ? "active" : ""} onClick={() => setGrid(true)} aria-label="Ver en tarjetas"><Grid2X2 size={16} /></button>
            <button className={!grid ? "active" : ""} onClick={() => setGrid(false)} aria-label="Ver en tabla"><List size={16} /></button>
          </div>
          {editable && <Button onClick={() => setModal({ open: true, proveedor: null })}><Plus size={16} /> Nuevo proveedor</Button>}
        </div>
      </div>
      <AsyncContent loading={list.loading} error={list.error} onRetry={list.reload} empty={!list.data?.length} emptyTitle="No hay proveedores">
        {grid ? (
          <div className="provider-grid">
            {list.data?.map((p) => (
              <Card className="provider-card" key={p.id}>
                <div className="provider-head">
                  <span>{initials(p.razonSocial)}</span>
                  <StatusToggle active={p.activo} onToggle={editable ? () => toggle(p) : undefined} />
                </div>
                <h3>{p.razonSocial}</h3>
                <code>NIT {p.nit}</code>
                <div className="provider-info">
                  <span><UserRound size={15} />{p.contacto ?? "Sin contacto"}</span>
                  <span><Phone size={15} />{p.telefono ?? "—"}</span>
                  <span><Mail size={15} />{p.email ?? "—"}</span>
                  <span><Clock3 size={15} />{p.tiempoEntregaDias} días de entrega</span>
                </div>
                {editable && (
                  <div className="provider-footer">
                    <button onClick={() => setModal({ open: true, proveedor: p })}><Pencil size={13} /> Editar</button>
                  </div>
                )}
              </Card>
            ))}
          </div>
        ) : (
          <Card className="list-card">
            <div className="table-scroll">
              <table className="data-table">
                <thead><tr><th>NIT</th><th>Razón social</th><th>Contacto</th><th>Teléfono</th><th>Correo</th><th className="num">Entrega</th><th>Estado</th>{editable && <th />}</tr></thead>
                <tbody>
                  {list.data?.map((p) => (
                    <tr key={p.id}>
                      <td><code>{p.nit}</code></td>
                      <td><strong>{p.razonSocial}</strong></td>
                      <td>{p.contacto ?? "—"}</td>
                      <td>{p.telefono ?? "—"}</td>
                      <td>{p.email ?? "—"}</td>
                      <td className="num">{p.tiempoEntregaDias} días</td>
                      <td><StatusToggle active={p.activo} onToggle={editable ? () => toggle(p) : undefined} /></td>
                      {editable && (
                        <td className="row-actions">
                          <button className="details-button" onClick={() => setModal({ open: true, proveedor: p })}><Pencil size={13} /> Editar</button>
                        </td>
                      )}
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </Card>
        )}
      </AsyncContent>
      <ProviderModal
        open={modal.open}
        proveedor={modal.proveedor}
        onClose={() => setModal({ open: false, proveedor: null })}
        onSaved={() => { setModal({ open: false, proveedor: null }); list.reload(); }}
      />
    </div>
  );
}

type ProveedorForm = {
  nit: string;
  razonSocial: string;
  contacto: string;
  telefono: string;
  email: string;
  tiempoEntregaDias: string;
};

function validarProveedor(form: ProveedorForm): Errors {
  const next: Errors = {};
  const nit = form.nit.trim();
  if (!nit) next.nit = "El NIT es obligatorio";
  else if (!isNit(nit)) next.nit = "El NIT debe tener el formato 900123456-7";
  if (!form.razonSocial.trim()) next.razonSocial = "La razón social es obligatoria";
  if (form.telefono.trim() && !isPhone(form.telefono.trim())) next.telefono = "El teléfono debe tener entre 7 y 15 dígitos";
  if (form.email.trim() && !isEmail(form.email.trim())) next.email = "El correo no tiene un formato válido";
  if (!isInteger(form.tiempoEntregaDias, 1, 60)) next.tiempoEntregaDias = "Debe ser un entero entre 1 y 60 días";
  return next;
}

const PROVEEDOR_VACIO: ProveedorForm = { nit: "", razonSocial: "", contacto: "", telefono: "", email: "", tiempoEntregaDias: "" };

function formularioProveedor(proveedor: ProveedorResponse | null): ProveedorForm {
  if (!proveedor) return PROVEEDOR_VACIO;
  return {
    nit: proveedor.nit,
    razonSocial: proveedor.razonSocial,
    contacto: proveedor.contacto ?? "",
    telefono: proveedor.telefono ?? "",
    email: proveedor.email ?? "",
    tiempoEntregaDias: String(proveedor.tiempoEntregaDias),
  };
}

function ProviderModal({ open, proveedor, onClose, onSaved }: Readonly<{ open: boolean; proveedor: ProveedorResponse | null; onClose: () => void; onSaved: () => void }>) {
  const toast = useToast();
  const [form, setForm] = useState<ProveedorForm>(PROVEEDOR_VACIO);
  const [errors, setErrors] = useState<Errors>({});
  const [formError, setFormError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (!open) return;
    setForm(formularioProveedor(proveedor));
    setErrors({});
    setFormError(null);
  }, [open, proveedor]);

  async function submit(event: FormEvent) {
    event.preventDefault();
    const next = validarProveedor(form);
    setErrors(next);
    if (hasErrors(next)) return;
    const body = {
      nit: form.nit.trim(),
      razonSocial: form.razonSocial.trim(),
      contacto: optional(form.contacto),
      telefono: optional(form.telefono),
      email: optional(form.email),
      tiempoEntregaDias: Number(form.tiempoEntregaDias),
    };
    setSaving(true);
    setFormError(null);
    try {
      if (proveedor) await proveedoresApi.actualizar(proveedor.id, body);
      else await proveedoresApi.crear(body);
      toast.success(proveedor ? "Proveedor actualizado" : "Proveedor creado");
      onSaved();
    } catch (err) {
      if (err instanceof ApiError) setErrors(err.fieldErrors());
      setFormError(mensajeDeError(err, "No fue posible guardar el proveedor"));
    } finally {
      setSaving(false);
    }
  }

  return (
    <Modal open={open} onClose={onClose} title={proveedor ? "Editar proveedor" : "Nuevo proveedor"}>
      <form onSubmit={submit} noValidate>
        <div className="form-grid">
          <FormField label="NIT" required error={errors.nit}><input value={form.nit} maxLength={14} onChange={(e) => setForm({ ...form, nit: e.target.value })} placeholder="900123456-7" /></FormField>
          <FormField label="Razón social" required error={errors.razonSocial}><input value={form.razonSocial} maxLength={150} onChange={(e) => setForm({ ...form, razonSocial: e.target.value })} /></FormField>
          <FormField label="Contacto" error={errors.contacto}><input value={form.contacto} maxLength={100} onChange={(e) => setForm({ ...form, contacto: e.target.value })} /></FormField>
          <FormField label="Teléfono" error={errors.telefono}><input value={form.telefono} maxLength={16} onChange={(e) => setForm({ ...form, telefono: e.target.value })} /></FormField>
          <FormField label="Correo" error={errors.email}><input value={form.email} type="email" maxLength={120} onChange={(e) => setForm({ ...form, email: e.target.value })} /></FormField>
          <FormField label="Tiempo de entrega (días)" required error={errors.tiempoEntregaDias}><input value={form.tiempoEntregaDias} inputMode="numeric" onChange={(e) => setForm({ ...form, tiempoEntregaDias: e.target.value })} /></FormField>
        </div>
        <FormError message={formError} />
        <div className="modal-actions">
          <Button variant="outline" onClick={onClose} disabled={saving}>Cancelar</Button>
          <Button type="submit" loading={saving}>{proveedor ? "Guardar cambios" : "Crear proveedor"}</Button>
        </div>
      </form>
    </Modal>
  );
}
