import { useEffect, useState, type FormEvent } from "react";
import { ApiError } from "../api/client";
import { clientesApi } from "../api/clientes";
import { useToast } from "../context/ToastContext";
import type { ClienteRequest, ClienteResponse } from "../types";
import { hasErrors, isDocumento, isEmail, isPhone, optional, type Errors } from "../utils/validation";
import { Button, FormError, FormField, Modal } from "./ui";

/** Alta y edición de clientes (RF-04). Se usa en Clientes y en el punto de venta. */
export default function CustomerFormModal({
  open,
  cliente,
  onClose,
  onSaved,
}: Readonly<{
  open: boolean;
  cliente?: ClienteResponse | null;
  onClose: () => void;
  onSaved: (cliente: ClienteResponse) => void;
}>) {
  const toast = useToast();
  const [form, setForm] = useState({ documento: "", nombre: "", telefono: "", email: "" });
  const [errors, setErrors] = useState<Errors>({});
  const [formError, setFormError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (!open) return;
    setForm({
      documento: cliente?.documento ?? "",
      nombre: cliente?.nombre ?? "",
      telefono: cliente?.telefono ?? "",
      email: cliente?.email ?? "",
    });
    setErrors({});
    setFormError(null);
  }, [open, cliente]);

  function validate() {
    const next: Errors = {};
    if (!form.documento.trim()) next.documento = "El documento es obligatorio";
    else if (!isDocumento(form.documento.trim())) next.documento = "El documento debe tener entre 5 y 20 dígitos";
    if (!form.nombre.trim()) next.nombre = "El nombre es obligatorio";
    if (form.telefono.trim() && !isPhone(form.telefono.trim())) next.telefono = "El teléfono debe tener entre 7 y 15 dígitos";
    if (form.email.trim() && !isEmail(form.email.trim())) next.email = "El correo no tiene un formato válido";
    return next;
  }

  async function submit(event: FormEvent) {
    event.preventDefault();
    const next = validate();
    setErrors(next);
    if (hasErrors(next)) return;
    const body: ClienteRequest = {
      documento: form.documento.trim(),
      nombre: form.nombre.trim(),
      telefono: optional(form.telefono),
      email: optional(form.email),
    };
    setSaving(true);
    setFormError(null);
    try {
      const saved = cliente ? await clientesApi.actualizar(cliente.id, body) : await clientesApi.crear(body);
      toast.success(cliente ? "Cliente actualizado" : "Cliente registrado");
      onSaved(saved);
    } catch (error) {
      if (error instanceof ApiError) {
        setErrors(error.fieldErrors());
        setFormError(error.codigo === "RECURSO_DUPLICADO" ? "Ya existe un cliente con ese documento" : error.message);
      } else setFormError("No fue posible guardar el cliente");
    } finally {
      setSaving(false);
    }
  }

  return (
    <Modal open={open} onClose={onClose} title={cliente ? "Editar cliente" : "Nuevo cliente"}>
      <form onSubmit={submit} noValidate>
        <div className="form-grid">
          <FormField label="Documento" required error={errors.documento}>
            <input value={form.documento} inputMode="numeric" maxLength={20} onChange={(e) => setForm({ ...form, documento: e.target.value })} placeholder="Ej. 1036648291" />
          </FormField>
          <FormField label="Nombre" required error={errors.nombre}>
            <input value={form.nombre} maxLength={150} onChange={(e) => setForm({ ...form, nombre: e.target.value })} placeholder="Nombre completo" />
          </FormField>
          <FormField label="Teléfono" error={errors.telefono}>
            <input value={form.telefono} maxLength={16} onChange={(e) => setForm({ ...form, telefono: e.target.value })} placeholder="3001234567" />
          </FormField>
          <FormField label="Correo" error={errors.email}>
            <input value={form.email} type="email" maxLength={120} onChange={(e) => setForm({ ...form, email: e.target.value })} placeholder="cliente@correo.com" />
          </FormField>
        </div>
        <FormError message={formError} />
        <div className="modal-actions">
          <Button variant="outline" onClick={onClose} disabled={saving}>Cancelar</Button>
          <Button type="submit" loading={saving}>{cliente ? "Guardar cambios" : "Registrar cliente"}</Button>
        </div>
      </form>
    </Modal>
  );
}
