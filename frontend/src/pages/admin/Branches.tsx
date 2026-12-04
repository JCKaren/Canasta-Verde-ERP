import { MapPin, Pencil, Plus, Store } from "lucide-react";
import { useEffect, useState, type FormEvent } from "react";
import { ApiError } from "../../api/client";
import { sucursalesApi } from "../../api/sucursales";
import { AsyncContent, Button, Card, FormError, FormField, IconAction, Modal, StatusToggle } from "../../components/ui";
import { useToast } from "../../context/ToastContext";
import { useApi } from "../../hooks/useApi";
import type { SucursalResponse } from "../../types";
import { hasErrors, type Errors } from "../../utils/validation";

export default function Branches() {
  const toast = useToast();
  const list = useApi(() => sucursalesApi.listar(false), []);
  const [modal, setModal] = useState<{ open: boolean; sucursal: SucursalResponse | null }>({ open: false, sucursal: null });

  async function toggle(s: SucursalResponse) {
    try {
      await (s.activa ? sucursalesApi.desactivar(s.id) : sucursalesApi.activar(s.id));
      toast.success(`Sucursal ${s.activa ? "desactivada" : "activada"}`);
      list.reload();
    } catch (error) {
      toast.error(error);
    }
  }

  return (
    <Card className="admin-card">
      <div className="admin-card-head">
        <div><span><Store size={18} /></span><h2>Sucursales</h2></div>
        <Button onClick={() => setModal({ open: true, sucursal: null })}><Plus size={15} /> Nueva sucursal</Button>
      </div>
      <AsyncContent loading={list.loading} error={list.error} onRetry={list.reload} empty={!list.data?.length} emptyTitle="No hay sucursales">
        <div className="table-scroll">
          <table className="data-table">
            <thead><tr><th>Nombre</th><th>Dirección</th><th>Ciudad</th><th>Estado</th><th /></tr></thead>
            <tbody>
              {list.data?.map((s) => (
                <tr key={s.id}>
                  <td><strong>{s.nombre}</strong></td>
                  <td><span className="icon-text"><MapPin size={14} />{s.direccion}</span></td>
                  <td>{s.ciudad}</td>
                  <td><StatusToggle active={s.activa} activeLabel="Activa" inactiveLabel="Inactiva" onToggle={() => toggle(s)} /></td>
                  <td className="row-actions">
                    <IconAction label={`Editar ${s.nombre}`} icon={Pencil} onClick={() => setModal({ open: true, sucursal: s })} />
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </AsyncContent>
      <BranchModal open={modal.open} sucursal={modal.sucursal} onClose={() => setModal({ open: false, sucursal: null })} onSaved={() => { setModal({ open: false, sucursal: null }); list.reload(); }} />
    </Card>
  );
}

function BranchModal({ open, sucursal, onClose, onSaved }: Readonly<{ open: boolean; sucursal: SucursalResponse | null; onClose: () => void; onSaved: () => void }>) {
  const toast = useToast();
  const [form, setForm] = useState({ nombre: "", direccion: "", ciudad: "" });
  const [errors, setErrors] = useState<Errors>({});
  const [formError, setFormError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (!open) return;
    setForm({ nombre: sucursal?.nombre ?? "", direccion: sucursal?.direccion ?? "", ciudad: sucursal?.ciudad ?? "" });
    setErrors({});
    setFormError(null);
  }, [open, sucursal]);

  async function submit(event: FormEvent) {
    event.preventDefault();
    const next: Errors = {};
    if (!form.nombre.trim()) next.nombre = "El nombre es obligatorio";
    if (!form.direccion.trim()) next.direccion = "La dirección es obligatoria";
    if (!form.ciudad.trim()) next.ciudad = "La ciudad es obligatoria";
    setErrors(next);
    if (hasErrors(next)) return;
    const body = { nombre: form.nombre.trim(), direccion: form.direccion.trim(), ciudad: form.ciudad.trim() };
    setSaving(true);
    setFormError(null);
    try {
      if (sucursal) await sucursalesApi.actualizar(sucursal.id, body);
      else await sucursalesApi.crear(body);
      toast.success(sucursal ? "Sucursal actualizada" : "Sucursal creada");
      onSaved();
    } catch (err) {
      if (err instanceof ApiError) setErrors(err.fieldErrors());
      setFormError(err instanceof Error ? err.message : "No fue posible guardar");
    } finally {
      setSaving(false);
    }
  }

  return (
    <Modal open={open} onClose={onClose} title={sucursal ? "Editar sucursal" : "Nueva sucursal"}>
      <form onSubmit={submit} noValidate>
        <FormField label="Nombre" required error={errors.nombre}><input value={form.nombre} maxLength={100} onChange={(e) => setForm({ ...form, nombre: e.target.value })} placeholder="Canasta Verde …" /></FormField>
        <div className="form-grid">
          <FormField label="Dirección" required error={errors.direccion}><input value={form.direccion} maxLength={200} onChange={(e) => setForm({ ...form, direccion: e.target.value })} /></FormField>
          <FormField label="Ciudad" required error={errors.ciudad}><input value={form.ciudad} maxLength={80} onChange={(e) => setForm({ ...form, ciudad: e.target.value })} /></FormField>
        </div>
        <FormError message={formError} />
        <div className="modal-actions">
          <Button variant="outline" onClick={onClose} disabled={saving}>Cancelar</Button>
          <Button type="submit" loading={saving}>Guardar</Button>
        </div>
      </form>
    </Modal>
  );
}
