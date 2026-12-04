import { Plus, UserCog } from "lucide-react";
import { useEffect, useState, type FormEvent } from "react";
import { ApiError } from "../../api/client";
import { usuariosApi } from "../../api/usuarios";
import { AsyncContent, Button, Card, FormError, FormField, Modal, StatusToggle } from "../../components/ui";
import { useAuth } from "../../context/AuthContext";
import { useToast } from "../../context/ToastContext";
import { useApi, useSucursales } from "../../hooks/useApi";
import type { Rol, UsuarioResponse } from "../../types";
import { initials } from "../../utils/format";
import { ROL_LABEL } from "../../utils/labels";
import { restringidoASucursal } from "../../utils/permissions";
import { hasErrors, isPassword, type Errors, mensajeDeError, errorCorreo } from "../../utils/validation";

export default function UsersPage() {
  const toast = useToast();
  const { user } = useAuth();
  const list = useApi(() => usuariosApi.listar(), []);
  const [open, setOpen] = useState(false);

  async function toggle(u: UsuarioResponse) {
    try {
      await (u.activo ? usuariosApi.desactivar(u.id) : usuariosApi.activar(u.id));
      toast.success(`Usuario ${u.activo ? "desactivado" : "activado"}`);
      list.reload();
    } catch (error) {
      toast.error(error);
    }
  }

  return (
    <Card className="admin-card">
      <div className="admin-card-head">
        <div><span><UserCog size={18} /></span><h2>Usuarios</h2></div>
        <Button onClick={() => setOpen(true)}><Plus size={15} /> Nuevo usuario</Button>
      </div>
      <AsyncContent loading={list.loading} error={list.error} onRetry={list.reload} empty={!list.data?.length} emptyTitle="No hay usuarios">
        <div className="table-scroll">
          <table className="data-table">
            <thead><tr><th>Nombre</th><th>Correo</th><th>Rol</th><th>Sucursal</th><th>Estado</th></tr></thead>
            <tbody>
              {list.data?.map((u) => (
                <tr key={u.id}>
                  <td><span className="person-cell"><i>{initials(u.nombre)}</i><strong>{u.nombre}</strong></span></td>
                  <td>{u.email}</td>
                  <td>{ROL_LABEL[u.rol]}</td>
                  <td>{u.sucursal ?? "Todas"}</td>
                  <td><StatusToggle active={u.activo} onToggle={u.id !== user?.id ? () => toggle(u) : undefined} /></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </AsyncContent>
      <UserModal open={open} onClose={() => setOpen(false)} onSaved={() => { setOpen(false); list.reload(); }} />
    </Card>
  );
}

type UsuarioForm = { nombre: string; email: string; password: string; rol: Rol; sucursalId: string };

function validarUsuario(form: UsuarioForm, necesitaSucursal: boolean): Errors {
  const next: Errors = {};
  const correo = errorCorreo(form.email);
  if (!form.nombre.trim()) next.nombre = "El nombre es obligatorio";
  if (correo) next.email = correo;
  if (!isPassword(form.password)) next.password = "Entre 8 y 72 caracteres, con letras y números";
  if (necesitaSucursal && !form.sucursalId) next.sucursalId = "La sucursal es obligatoria para este rol";
  return next;
}

function UserModal({ open, onClose, onSaved }: Readonly<{ open: boolean; onClose: () => void; onSaved: () => void }>) {
  const toast = useToast();
  const sucursales = useSucursales(true);
  const [form, setForm] = useState<UsuarioForm>({ nombre: "", email: "", password: "", rol: "CAJERO", sucursalId: "" });
  const [errors, setErrors] = useState<Errors>({});
  const [formError, setFormError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);
  const necesitaSucursal = restringidoASucursal(form.rol);

  useEffect(() => {
    if (!open) return;
    setForm({ nombre: "", email: "", password: "", rol: "CAJERO", sucursalId: "" });
    setErrors({});
    setFormError(null);
  }, [open]);

  async function submit(event: FormEvent) {
    event.preventDefault();
    const next = validarUsuario(form, necesitaSucursal);
    setErrors(next);
    if (hasErrors(next)) return;
    setSaving(true);
    setFormError(null);
    try {
      await usuariosApi.crear({
        nombre: form.nombre.trim(),
        email: form.email.trim().toLowerCase(),
        password: form.password,
        rol: form.rol,
        sucursalId: necesitaSucursal ? Number(form.sucursalId) : null,
      });
      toast.success("Usuario creado");
      onSaved();
    } catch (err) {
      if (err instanceof ApiError) setErrors(err.fieldErrors());
      setFormError(mensajeDeError(err, "No fue posible crear el usuario"));
    } finally {
      setSaving(false);
    }
  }

  return (
    <Modal open={open} onClose={onClose} title="Nuevo usuario">
      <form onSubmit={submit} noValidate>
        <div className="form-grid">
          <FormField label="Nombre" required error={errors.nombre}><input value={form.nombre} maxLength={120} onChange={(e) => setForm({ ...form, nombre: e.target.value })} /></FormField>
          <FormField label="Correo" required error={errors.email}><input value={form.email} type="email" maxLength={120} onChange={(e) => setForm({ ...form, email: e.target.value })} /></FormField>
          <FormField label="Contraseña" required error={errors.password} hint="Mínimo 8 caracteres con letras y números"><input value={form.password} type="password" maxLength={72} autoComplete="new-password" onChange={(e) => setForm({ ...form, password: e.target.value })} /></FormField>
          <FormField label="Rol" required error={errors.rol}>
            <select value={form.rol} onChange={(e) => setForm({ ...form, rol: e.target.value as Rol })}>
              {(Object.keys(ROL_LABEL) as Rol[]).map((r) => <option key={r} value={r}>{ROL_LABEL[r]}</option>)}
            </select>
          </FormField>
          {necesitaSucursal && (
            <FormField label="Sucursal" required error={errors.sucursalId}>
              <select value={form.sucursalId} onChange={(e) => setForm({ ...form, sucursalId: e.target.value })}>
                <option value="">Seleccione una sucursal</option>
                {sucursales.map((s) => <option key={s.id} value={s.id}>{s.nombre}</option>)}
              </select>
            </FormField>
          )}
        </div>
        <FormError message={formError} />
        <div className="modal-actions">
          <Button variant="outline" onClick={onClose} disabled={saving}>Cancelar</Button>
          <Button type="submit" loading={saving}>Crear usuario</Button>
        </div>
      </form>
    </Modal>
  );
}
