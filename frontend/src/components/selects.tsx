import { useAuth } from "../context/AuthContext";
import { useCategorias, useSucursales } from "../hooks/useApi";

function numeroOpcional(valor: string) {
  return valor ? Number(valor) : null;
}

function SucursalFija({ id, nombre }: Readonly<{ id?: number | null; nombre?: string | null }>) {
  const valor = id ?? "";
  return (
    <select value={valor} disabled aria-label="Sucursal">
      <option value={valor}>{nombre}</option>
    </select>
  );
}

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
  if (restringido) return <SucursalFija id={user?.sucursalId} nombre={user?.sucursal} />;
  return (
    <select
      value={value ?? ""}
      onChange={(event) => onChange(numeroOpcional(event.target.value))}
      aria-label="Sucursal"
    >
      <option value="">{allowAll ? allLabel : "Seleccione una sucursal"}</option>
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
      onChange={(event) => onChange(numeroOpcional(event.target.value))}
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
