import { Pencil, Plus } from "lucide-react";
import { useEffect, useState, type FormEvent } from "react";
import { ApiError } from "../api/client";
import { productosApi } from "../api/productos";
import { proveedoresApi } from "../api/proveedores";
import { CategoriaSelect } from "../components/selects";
import { AsyncContent, Button, Card, FormError, FormField, Modal, PageHeader, SearchInput, StatusToggle } from "../components/ui";
import { ProductImageField, ProductThumb } from "../components/ProductImage";
import { useAuth } from "../context/AuthContext";
import { useToast } from "../context/ToastContext";
import { useApi, useCategorias, useDebounced } from "../hooks/useApi";
import type { ProductoResponse } from "../types";
import { money, percent } from "../utils/format";
import { hasErrors, isCodigoProducto, isMoney, type Errors, mensajeDeError } from "../utils/validation";

export default function Products() {
  const { can } = useAuth();
  const toast = useToast();
  const editable = can("gestionarCatalogo");
  const [texto, setTexto] = useState("");
  const [categoriaId, setCategoriaId] = useState<number | null>(null);
  const [proveedorId, setProveedorId] = useState<number | null>(null);
  const [activo, setActivo] = useState<"" | "true" | "false">("true");
  const [modal, setModal] = useState<{ open: boolean; producto: ProductoResponse | null }>({ open: false, producto: null });
  const [toggling, setToggling] = useState<number | null>(null);
  const debounced = useDebounced(texto);
  // CAJERO no puede leer proveedores (403): el filtro solo se carga para quien puede.
  const proveedores = useApi(() => proveedoresApi.buscar({}), [], can("verProveedores"));

  const list = useApi(
    () => productosApi.buscar({ texto: debounced, categoriaId, proveedorId, activo: activo === "" ? null : activo === "true" }),
    [debounced, categoriaId, proveedorId, activo],
  );

  async function toggle(producto: ProductoResponse) {
    setToggling(producto.id);
    try {
      await (producto.activo ? productosApi.desactivar(producto.id) : productosApi.activar(producto.id));
      toast.success(`Producto ${producto.activo ? "desactivado" : "activado"}`);
      list.reload();
    } catch (error) {
      toast.error(error);
    } finally {
      setToggling(null);
    }
  }

  return (
    <div>
      <PageHeader
        title="Productos"
      />
      <Card className="list-card">
        <div className="list-toolbar">
          <SearchInput value={texto} onChange={setTexto} placeholder="Buscar por nombre o código…" />
          <CategoriaSelect value={categoriaId} onChange={setCategoriaId} />
          {can("verProveedores") && (
            <select value={proveedorId ?? ""} onChange={(e) => setProveedorId(e.target.value ? Number(e.target.value) : null)} aria-label="Proveedor">
              <option value="">Todos los proveedores</option>
              {(proveedores.data ?? []).map((p) => <option key={p.id} value={p.id}>{p.razonSocial}</option>)}
            </select>
          )}
          <select value={activo} onChange={(e) => setActivo(e.target.value as "" | "true" | "false")} aria-label="Estado">
            <option value="true">Activos</option>
            <option value="false">Inactivos</option>
            <option value="">Todos</option>
          </select>
          {editable && (
            <div className="toolbar-actions">
              <Button onClick={() => setModal({ open: true, producto: null })}><Plus size={16} /> Nuevo producto</Button>
            </div>
          )}
        </div>
        <AsyncContent loading={list.loading} error={list.error} onRetry={list.reload} empty={!list.data?.length} emptyTitle="No hay productos" emptyText="No se encontraron productos con estos filtros.">
          <div className="table-scroll">
            <table className="data-table">
              <thead>
                <tr><th /><th>Código</th><th>Nombre</th><th>Categoría</th><th>Proveedor</th><th className="num">Costo</th><th className="num">Precio</th><th className="num">Margen</th><th>Estado</th>{editable && <th />}</tr>
              </thead>
              <tbody>
                {list.data?.map((item) => (
                  <tr key={item.id}>
                    <td><span className="product-thumb"><ProductThumb src={item.imagenUrl} alt={item.nombre} size={16} /></span></td>
                    <td><code>{item.codigo}</code></td>
                    <td><strong>{item.nombre}</strong></td>
                    <td>{item.categoria}</td>
                    <td>{item.proveedor}</td>
                    <td className="num">{money(item.costoUnitario)}</td>
                    <td className="amount">{money(item.precioVenta)}</td>
                    <td className="num"><span className="margin">{money(item.margenUnitario)} · {percent((item.margenUnitario / item.precioVenta) * 100)}</span></td>
                    <td><StatusToggle active={item.activo} disabled={toggling === item.id} onToggle={editable ? () => toggle(item) : undefined} /></td>
                    {editable && (
                      <td className="row-actions">
                        <button className="details-button" onClick={() => setModal({ open: true, producto: item })}><Pencil size={13} /> Editar</button>
                      </td>
                    )}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </AsyncContent>
      </Card>
      <ProductModal
        open={modal.open}
        producto={modal.producto}
        onClose={() => setModal({ open: false, producto: null })}
        onSaved={() => { setModal({ open: false, producto: null }); list.reload(); }}
      />
    </div>
  );
}

type ProductoForm = {
  codigo: string;
  nombre: string;
  categoriaId: string;
  proveedorId: string;
  costoUnitario: string;
  precioVenta: string;
  imagenUrl: string;
};

function errorDinero(valor: string, obligatorio: string) {
  if (!valor.trim()) return obligatorio;
  if (!isMoney(valor)) return "Debe ser mayor que cero, con máximo 2 decimales";
  return null;
}

function errorCodigo(codigo: string) {
  if (!codigo.trim()) return "El código es obligatorio";
  if (!isCodigoProducto(codigo.trim())) return "Solo letras, números y guiones (3 a 30)";
  return null;
}

function validarProducto(form: ProductoForm, precioMenor: boolean): Errors {
  const next: Errors = {};
  const codigo = errorCodigo(form.codigo);
  if (codigo) next.codigo = codigo;
  if (!form.nombre.trim()) next.nombre = "El nombre es obligatorio";
  if (!form.categoriaId) next.categoriaId = "La categoría es obligatoria";
  if (!form.proveedorId) next.proveedorId = "El proveedor es obligatorio";
  const costo = errorDinero(form.costoUnitario, "El costo unitario es obligatorio");
  if (costo) next.costoUnitario = costo;
  const precio = errorDinero(form.precioVenta, "El precio de venta es obligatorio");
  if (precio) next.precioVenta = precio;
  else if (precioMenor) next.precioVenta = "El precio de venta debe ser mayor o igual al costo";
  return next;
}

const PRODUCTO_VACIO: ProductoForm = { codigo: "", nombre: "", categoriaId: "", proveedorId: "", costoUnitario: "", precioVenta: "", imagenUrl: "" };

function formularioProducto(producto: ProductoResponse | null): ProductoForm {
  if (!producto) return PRODUCTO_VACIO;
  return {
    codigo: producto.codigo,
    nombre: producto.nombre,
    categoriaId: String(producto.categoriaId),
    proveedorId: String(producto.proveedorId),
    costoUnitario: String(producto.costoUnitario),
    precioVenta: String(producto.precioVenta),
    imagenUrl: producto.imagenUrl ?? "",
  };
}

function ProductModal({ open, producto, onClose, onSaved }: Readonly<{ open: boolean; producto: ProductoResponse | null; onClose: () => void; onSaved: () => void }>) {
  const toast = useToast();
  const categorias = useCategorias();
  const proveedores = useApi(() => proveedoresApi.buscar({ activo: true }), [], open);
  const [form, setForm] = useState<ProductoForm>(PRODUCTO_VACIO);
  const [errors, setErrors] = useState<Errors>({});
  const [formError, setFormError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (!open) return;
    setForm(formularioProducto(producto));
    setErrors({});
    setFormError(null);
  }, [open, producto]);

  const costo = Number(form.costoUnitario);
  const precio = Number(form.precioVenta);
  const margenValido = isMoney(form.costoUnitario) && isMoney(form.precioVenta);
  const precioMenor = margenValido && precio < costo;

  async function submit(event: FormEvent) {
    event.preventDefault();
    const next = validarProducto(form, precioMenor);
    setErrors(next);
    if (hasErrors(next)) return;
    const body = {
      codigo: form.codigo.trim().toUpperCase(),
      nombre: form.nombre.trim(),
      categoriaId: Number(form.categoriaId),
      proveedorId: Number(form.proveedorId),
      costoUnitario: costo,
      precioVenta: precio,
      imagenUrl: form.imagenUrl || null,
    };
    setSaving(true);
    setFormError(null);
    try {
      if (producto) await productosApi.actualizar(producto.id, body);
      else await productosApi.crear(body);
      toast.success(producto ? "Producto actualizado" : "Producto creado");
      onSaved();
    } catch (err) {
      if (err instanceof ApiError) setErrors(err.fieldErrors());
      setFormError(mensajeDeError(err, "No fue posible guardar el producto"));
    } finally {
      setSaving(false);
    }
  }

  return (
    <Modal open={open} onClose={onClose} title={producto ? "Editar producto" : "Nuevo producto"}>
      <form onSubmit={submit} noValidate>
        <div className="form-grid">
          <FormField label="Código" required error={errors.codigo}>
            <input value={form.codigo} maxLength={30} onChange={(e) => setForm({ ...form, codigo: e.target.value })} placeholder="Ej. LAC-020" />
          </FormField>
          <FormField label="Nombre" required error={errors.nombre}>
            <input value={form.nombre} maxLength={150} onChange={(e) => setForm({ ...form, nombre: e.target.value })} placeholder="Nombre del producto" />
          </FormField>
          <FormField label="Categoría" required error={errors.categoriaId}>
            <select value={form.categoriaId} onChange={(e) => setForm({ ...form, categoriaId: e.target.value })}>
              <option value="">Seleccione una categoría</option>
              {categorias.map((c) => <option key={c.id} value={c.id}>{c.nombre}</option>)}
            </select>
          </FormField>
          <FormField label="Proveedor" required error={errors.proveedorId}>
            <select value={form.proveedorId} onChange={(e) => setForm({ ...form, proveedorId: e.target.value })}>
              <option value="">Seleccione un proveedor</option>
              {(proveedores.data ?? []).map((p) => <option key={p.id} value={p.id}>{p.razonSocial}</option>)}
            </select>
          </FormField>
          <FormField label="Costo unitario (COP)" required error={errors.costoUnitario}>
            <input value={form.costoUnitario} inputMode="decimal" onChange={(e) => setForm({ ...form, costoUnitario: e.target.value })} placeholder="0" />
          </FormField>
          <FormField label="Precio de venta (COP)" required error={errors.precioVenta}>
            <input value={form.precioVenta} inputMode="decimal" onChange={(e) => setForm({ ...form, precioVenta: e.target.value })} placeholder="0" />
          </FormField>
        </div>
        <ProductImageField value={form.imagenUrl} onChange={(imagenUrl) => setForm({ ...form, imagenUrl })} error={errors.imagenUrl} />
        <div className={`margin-preview ${precioMenor ? "is-invalid" : ""}`}>
          <span>Margen unitario</span>
          <strong>{margenValido ? `${money(precio - costo)} · ${percent(((precio - costo) / precio) * 100)}` : "—"}</strong>
        </div>
        <FormError message={formError} />
        <div className="modal-actions">
          <Button variant="outline" onClick={onClose} disabled={saving}>Cancelar</Button>
          <Button type="submit" loading={saving}>{producto ? "Guardar cambios" : "Crear producto"}</Button>
        </div>
      </form>
    </Modal>
  );
}
