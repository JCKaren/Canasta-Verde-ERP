import type { PaginaResponse } from "../types";

/** Recorre todas las páginas de un listado (máx. 100 por página en el backend) para exportar. */
export async function fetchAllPages<T>(
  fetchPage: (page: number) => Promise<PaginaResponse<T>>,
  maxRows = 5000,
): Promise<T[]> {
  const rows: T[] = [];
  let page = 0;
  while (rows.length < maxRows) {
    const result = await fetchPage(page);
    rows.push(...result.contenido);
    page += 1;
    if (page >= result.totalPaginas) break;
  }
  return rows;
}
