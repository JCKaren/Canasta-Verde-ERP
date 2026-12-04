import { FolderTree, Pencil, Plus, Trash2 } from "lucide-react";
import { useEffect, useState, type FormEvent } from "react";
import { ApiError } from "../../api/client";
import { categoriasApi } from "../../api/categorias";
import { AsyncContent, Button, Card, ConfirmDialog, FormError, FormField, IconAction, Modal } from "../../components/ui";
import { useToast } from "../../context/ToastContext";
import { useApi } from "../../hooks/useApi";
import type { CategoriaResponse } from "../../types";
import { hasErrors, optional, type Errors } from "../../utils/validation";

export default function Categories() {
  const toast = useToast();
  const list = useApi(() => categoriasApi.listar(), []);
  const [modal, setModal] = useState<{ open: boolean; categoria: CategoriaResponse | null }>({ open: false, categoria: null });
  const [deleting, setDeleting] = useState<CategoriaResponse | null>(null);
  const [working, setWorking] = useState(false);

  async function eliminar() {
    if (!deleting) return;
    setWorking(true);
    try {
      await categoriasApi.eliminar(deleting.id);
      toast.success("Categoría eliminada");
      setDeleting(null);
      list.reload();
    } catch (error) {
      toast.error(error);
    } finally {
      setWorking(false);
    }
  }

  return (
    <Card className="admin-card">
      <div className="admin-card-head">
        <div><span><FolderTree size={18} /></span><h2>Categorías</h2></div>
        <Button onClick={() => setModal({ open: true, categoria: null })}><Plus size={15} /> Nueva categoría</Button>
      </div>
      <AsyncContent loading={list.loading} error={list.error} onRetry={list.reload} empty={!list.data?.length} emptyTitle="No hay categorías">
        <div className="table-scroll">
          <table className="data-table">
            <thead><tr><th>Nombre</th><th>Descripción</th><th /></tr></thead>
            <tbody>
              {list.data?.map((c) => (
                <tr key={c.id}>
                  <td><strong>{c.nombre}</strong></td>
                  <td>{c.descripcion ?? "—"}</td>
                  <td className="row-actions">
                    <IconAction label={`Editar ${c.nombre}`} icon={Pencil} onClick={() => setModal({ open: true, categoria: c })} />
                    <IconAction label={`Eliminar ${c.nombre}`} icon={Trash2} danger onClick={() => setDeleting(c)} />
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </AsyncContent>
      <CategoryModal open={modal.open} categoria={modal.categoria} onClose={() => setModal({ open: false, categoria: null })} onSaved={() => { setModal({ open: false, categoria: null }); list.reload(); }} />
      <ConfirmDialog
        open={deleting != null}
        title="Eliminar categoría"
        danger
        confirmLabel="Eliminar"
        loading={working}
        onClose={() => setDeleting(null)}
        onConfirm={eliminar}
        message={<p>¿Eliminar la categoría <b>{deleting?.nombre}</b>? Si tiene productos asociados, el sistema no permitirá eliminarla.</p>}
      />
    </Card>
  );
}

function CategoryModal({ open, categoria, onClose, onSaved }: Readonly<{ open: boolean; categoria: CategoriaResponse | null; onClose: () => void; onSaved: () => void }>) {
  const toast = useToast();
  const [form, setForm] = useState({ nombre: "", descripcion: "" });
  const [errors, setErrors] = useState<Errors>({});
  const [formError, setFormError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (!open) return;
    setForm({ nombre: categoria?.nombre ?? "", descripcion: categoria?.descripcion ?? "" });
    setErrors({});
    setFormError(null);
  }, [open, categoria]);

  async function submit(event: FormEvent) {
    event.preventDefault();
    const next: Errors = {};
    if (!form.nombre.trim()) next.nombre = "El nombre es obligatorio";
    setErrors(next);
    if (hasErrors(next)) return;
    const body = { nombre: form.nombre.trim(), descripcion: optional(form.descripcion) };
    setSaving(true);
    setFormError(null);
    try {
      if (categoria) await categoriasApi.actualizar(categoria.id, body);
      else await categoriasApi.crear(body);
      toast.success(categoria ? "Categoría actualizada" : "Categoría creada");
      onSaved();
    } catch (err) {
      if (err instanceof ApiError) setErrors(err.fieldErrors());
      setFormError(err instanceof Error ? err.message : "No fue posible guardar");
    } finally {
      setSaving(false);
    }
  }

  return (
    <Modal open={open} onClose={onClose} title={categoria ? "Editar categoría" : "Nueva categoría"}>
      <form onSubmit={submit} noValidate>
        <FormField label="Nombre" required error={errors.nombre}><input value={form.nombre} maxLength={80} onChange={(e) => setForm({ ...form, nombre: e.target.value })} /></FormField>
        <FormField label="Descripción" error={errors.descripcion}><textarea value={form.descripcion} maxLength={255} rows={3} onChange={(e) => setForm({ ...form, descripcion: e.target.value })} /></FormField>
        <FormError message={formError} />
        <div className="modal-actions">
          <Button variant="outline" onClick={onClose} disabled={saving}>Cancelar</Button>
          <Button type="submit" loading={saving}>Guardar</Button>
        </div>
      </form>
    </Modal>
  );
}
