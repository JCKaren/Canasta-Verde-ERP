import { ChevronDown, ChevronRight, ShieldCheck } from "lucide-react";
import { Fragment, useState } from "react";
import { bitacoraApi } from "../../api/bitacora";
import { AsyncContent, Card, Pagination, SearchInput, StatusBadge } from "../../components/ui";
import { useApi, useDebounced } from "../../hooks/useApi";
import type { TipoRegistro } from "../../types";
import { addDays, dateTime, toIsoDate } from "../../utils/format";
import { RESULTADO_LABEL, TIPO_REGISTRO_LABEL } from "../../utils/labels";

function ChevronExpand({ abierto }: Readonly<{ abierto: boolean }>) {
  return abierto ? <ChevronDown size={15} /> : <ChevronRight size={15} />;
}

export default function Audit() {
  const [tipo, setTipo] = useState<TipoRegistro | "">("");
  const [usuario, setUsuario] = useState("");
  const [entidad, setEntidad] = useState("");
  const [desde, setDesde] = useState(toIsoDate(addDays(new Date(), -6)));
  const [hasta, setHasta] = useState(toIsoDate(new Date()));
  const [page, setPage] = useState(0);
  const [expanded, setExpanded] = useState<number | null>(null);
  const debouncedUsuario = useDebounced(usuario);
  const debouncedEntidad = useDebounced(entidad);
  const valido = !desde || !hasta || desde <= hasta;

  const list = useApi(
    () => bitacoraApi.buscar({ tipo, usuario: debouncedUsuario, entidad: debouncedEntidad, desde, hasta, page, size: 50, sort: "fecha,desc" }),
    [tipo, debouncedUsuario, debouncedEntidad, desde, hasta, page],
    valido,
  );

  const reset = <T,>(setter: (v: T) => void) => (v: T) => { setter(v); setPage(0); };

  return (
    <Card className="admin-card">
      <div className="admin-card-head">
        <div><span><ShieldCheck size={18} /></span><h2>Bitácora</h2></div>
      </div>
      <div className="list-toolbar audit-toolbar">
        <select value={tipo} onChange={(e) => reset(setTipo)(e.target.value as TipoRegistro | "")} aria-label="Tipo">
          <option value="">Todos los tipos</option>
          {(Object.keys(TIPO_REGISTRO_LABEL) as TipoRegistro[]).map((t) => <option key={t} value={t}>{TIPO_REGISTRO_LABEL[t]}</option>)}
        </select>
        <SearchInput value={usuario} onChange={reset(setUsuario)} placeholder="Usuario (correo)…" />
        <SearchInput value={entidad} onChange={reset(setEntidad)} placeholder="Entidad (Venta, Orden…)" />
        <label className="inline-field"><span>Desde</span><input type="date" value={desde} max={hasta} onChange={(e) => reset(setDesde)(e.target.value)} /></label>
        <label className="inline-field"><span>Hasta</span><input type="date" value={hasta} min={desde} onChange={(e) => reset(setHasta)(e.target.value)} /></label>
      </div>
      {!valido && <p className="field-error toolbar-error">La fecha inicial no puede ser posterior a la final.</p>}
      <AsyncContent loading={list.loading} error={list.error} onRetry={list.reload} empty={!list.data?.contenido.length} emptyTitle="Sin registros" emptyText="No hay operaciones registradas con estos filtros.">
        <div className="table-scroll">
          <table className="data-table">
            <thead><tr><th /><th>Fecha</th><th>Tipo</th><th>Usuario</th><th>Acción</th><th>Entidad</th><th>Resultado</th></tr></thead>
            <tbody>
              {list.data?.contenido.map((r) => (
                <Fragment key={r.id}>
                  <tr className={r.detalle ? "clickable" : ""} onClick={() => r.detalle && setExpanded(expanded === r.id ? null : r.id)}>
                    <td>{r.detalle ? <ChevronExpand abierto={expanded === r.id} /> : null}</td>
                    <td className="date-cell">{dateTime(r.fecha)}</td>
                    <td>{TIPO_REGISTRO_LABEL[r.tipo]}</td>
                    <td>{r.usuario}</td>
                    <td><strong>{r.accion}</strong></td>
                    <td>{r.entidad}</td>
                    <td><StatusBadge value={r.resultado} label={RESULTADO_LABEL[r.resultado]} /></td>
                  </tr>
                  {expanded === r.id && r.detalle && (
                    <tr className="detail-row"><td /><td colSpan={6}><pre>{r.detalle}</pre></td></tr>
                  )}
                </Fragment>
              ))}
            </tbody>
          </table>
        </div>
      </AsyncContent>
      {list.data && <Pagination page={list.data.pagina} size={list.data.tamano} total={list.data.totalElementos} totalPages={list.data.totalPaginas} onChange={setPage} />}
    </Card>
  );
}
