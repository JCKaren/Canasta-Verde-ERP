type Cell = string | number | boolean | null | undefined;

/** Descarga un CSV compatible con Excel (UTF-8 con BOM y separador ";"). */
export function downloadCsv(filename: string, rows: Cell[][]) {
  const escape = (cell: Cell) => {
    const text = cell == null ? "" : String(cell);
    return /[";\n\r]/.test(text) ? `"${text.replace(/"/g, '""')}"` : text;
  };
  const content = "﻿" + rows.map((row) => row.map(escape).join(";")).join("\r\n");
  const url = URL.createObjectURL(new Blob([content], { type: "text/csv;charset=utf-8" }));
  const anchor = document.createElement("a");
  anchor.href = url;
  anchor.download = filename.endsWith(".csv") ? filename : `${filename}.csv`;
  document.body.appendChild(anchor);
  anchor.click();
  anchor.remove();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}
