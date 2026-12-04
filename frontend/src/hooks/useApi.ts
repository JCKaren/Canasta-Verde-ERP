import { useCallback, useEffect, useRef, useState } from "react";
import { sucursalesApi } from "../api/sucursales";
import { categoriasApi } from "../api/categorias";
import type { CategoriaResponse, SucursalResponse } from "../types";

/**
 * Ejecuta una petición cuando cambian sus dependencias y expone datos, carga, error y recarga.
 * Descarta respuestas viejas si el usuario cambia los filtros antes de que lleguen.
 */
export function useApi<T>(fetcher: () => Promise<T>, deps: unknown[], enabled = true) {
  const [data, setData] = useState<T | null>(null);
  const [loading, setLoading] = useState(enabled);
  const [error, setError] = useState<unknown>(null);
  const [version, setVersion] = useState(0);
  const fetcherRef = useRef(fetcher);
  fetcherRef.current = fetcher;

  useEffect(() => {
    if (!enabled) {
      setLoading(false);
      return;
    }
    let active = true;
    setLoading(true);
    setError(null);
    fetcherRef
      .current()
      .then((result) => active && setData(result))
      .catch((err) => active && setError(err))
      .finally(() => active && setLoading(false));
    return () => {
      active = false;
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [...deps, version, enabled]);

  const reload = useCallback(() => setVersion((v) => v + 1), []);
  return { data, loading, error, reload, setData };
}

/** Sucursales (todas las puede leer cualquier rol autenticado). */
export function useSucursales(soloActivas = true) {
  const { data } = useApi<SucursalResponse[]>(() => sucursalesApi.listar(soloActivas), [soloActivas]);
  return data ?? [];
}

/** Categorías (lectura para todos los roles). */
export function useCategorias() {
  const { data } = useApi<CategoriaResponse[]>(() => categoriasApi.listar(), []);
  return data ?? [];
}

/** Retrasa un valor (búsquedas mientras se escribe). */
export function useDebounced<T>(value: T, ms = 350) {
  const [debounced, setDebounced] = useState(value);
  useEffect(() => {
    const timer = window.setTimeout(() => setDebounced(value), ms);
    return () => window.clearTimeout(timer);
  }, [value, ms]);
  return debounced;
}
