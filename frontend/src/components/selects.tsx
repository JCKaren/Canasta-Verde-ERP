import { useAuth } from "../context/AuthContext";
import { useCategorias, useSucursales } from "../hooks/useApi";

/**
 * Selector de sucursal. Para ADMIN_SUCURSAL y CAJERO queda fijo en su sucursal,
 * porque el backend rechaza (403 SUCURSAL_NO_AUTORIZADA) cualquier otra.
 */
export function SucursalSelect({
  value,
  onChange,
  allowAll = true,
  allLabel = "Todas las sucursales",
}: Readonly<{
  value: number | null;
  onChange: (value: number | null) => void;
  allowAll?: boolean;
  allLabel?: string;
}>) {
  const { user, restringido } = useAuth();
  const sucursales = useSucursales(true);
  if (restringido) {
    return (
      <select value={user?.sucursalId ?? ""} disabled aria-label="Sucursal">
        <option value={user?.sucursalId ?? ""}>{user?.sucursal}</option>
      </select>
    );
  }
  return (
    <select
      value={value ?? ""}
      onChange={(event) => onChange(event.target.value ? Number(event.target.value) : null)}
      aria-label="Sucursal"
    >
      {allowAll ? <option value="">{allLabel}</option> : <option value="">Seleccione una sucursal</option>}
      {sucursales.map((sucursal) => (
        <option key={sucursal.id} value={sucursal.id}>
          {sucursal.nombre}
        </option>
      ))}
    </select>
  );
}

export function CategoriaSelect({
  value,
  onChange,
  allLabel = "Todas las categorías",
}: Readonly<{
  value: number | null;
  onChange: (value: number | null) => void;
  allLabel?: string;
}>) {
  const categorias = useCategorias();
  return (
    <select
      value={value ?? ""}
      onChange={(event) => onChange(event.target.value ? Number(event.target.value) : null)}
      aria-label="Categoría"
    >
      <option value="">{allLabel}</option>
      {categorias.map((categoria) => (
        <option key={categoria.id} value={categoria.id}>
          {categoria.nombre}
        </option>
      ))}
    </select>
  );
}

/** Sucursal efectiva para consultas: la del usuario si está restringido, o la elegida. */
export function useSucursalEfectiva(elegida: number | null) {
  const { user, restringido } = useAuth();
  return restringido ? (user?.sucursalId ?? null) : elegida;
}
