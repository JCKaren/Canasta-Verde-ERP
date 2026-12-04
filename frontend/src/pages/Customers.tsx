import { Pencil, Plus, ShoppingCart } from "lucide-react";
import { useState } from "react";
import { clientesApi } from "../api/clientes";
import { ventasApi } from "../api/ventas";
import CustomerFormModal from "../components/CustomerForm";
import { AsyncContent, Button, Card, Drawer, IconAction, PageHeader, Pagination, SearchInput, StatusBadge } from "../components/ui";
import { useApi, useDebounced } from "../hooks/useApi";
import type { ClienteResponse } from "../types";
import { addDays, dateTime, money, shortDate, toIsoDate } from "../utils/format";
import { ESTADO_VENTA_LABEL } from "../utils/labels";

export default function Customers() {
  const [texto, setTexto] = useState("");
  const [page, setPage] = useState(0);
  const [modal, setModal] = useState<{ open: boolean; cliente: ClienteResponse | null }>({ open: false, cliente: null });
  const [detalle, setDetalle] = useState<ClienteResponse | null>(null);
  const debounced = useDebounced(texto);

  const list = useApi(() => clientesApi.buscar({ texto: debounced, page, size: 20, sort: "nombre" }), [debounced, page]);
  // Historial del último año (el backend limita las consultas a 366 días).
  const compras = useApi(
    () => ventasApi.buscar({ clienteId: detalle!.id, desde: toIsoDate(addDays(new Date(), -365)), size: 20, sort: "fecha,desc" }),
    [detalle?.id],
    detalle != null,
  );

  return (
    <div>
      <PageHeader
        eyebrow="CLIENTES"
        title="Clientes"
        description="Clientes registrados y su historial de compras."
      />
      <Card className="list-card">
        <div className="list-toolbar">
          <SearchInput value={texto} onChange={(v) => { setTexto(v); setPage(0); }} placeholder="Buscar por nombre o documento…" />
          <div className="toolbar-actions">
            <Button onClick={() => setModal({ open: true, cliente: null })}><Plus size={16} /> Nuevo cliente</Button>
          </div>
        </div>
        <AsyncContent loading={list.loading} error={list.error} onRetry={list.reload} empty={!list.data?.contenido.length} emptyTitle="No hay clientes">
          <div className="table-scroll">
            <table className="data-table">
              <thead><tr><th>Documento</th><th>Nombre</th><th>Teléfono</th><th>Correo</th><th>Registro</th><th /></tr></thead>
              <tbody>
                {list.data?.contenido.map((c) => (
                  <tr key={c.id}>
                    <td><code>{c.documento}</code></td>
                    <td className="customer-name">{c.nombre}</td>
                    <td>{c.telefono ?? "—"}</td>
                    <td>{c.email ?? "—"}</td>
                    <td className="date-cell">{shortDate(c.fechaRegistro)}</td>
                    <td className="row-actions">
                      <IconAction label={`Ver compras de ${c.nombre}`} icon={ShoppingCart} onClick={() => setDetalle(c)} />
                      <IconAction label={`Editar ${c.nombre}`} icon={Pencil} onClick={() => setModal({ open: true, cliente: c })} />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </AsyncContent>
        {list.data && <Pagination page={list.data.pagina} size={list.data.tamano} total={list.data.totalElementos} totalPages={list.data.totalPaginas} onChange={setPage} />}
      </Card>

      <CustomerFormModal
        open={modal.open}
        cliente={modal.cliente}
        onClose={() => setModal({ open: false, cliente: null })}
        onSaved={() => { setModal({ open: false, cliente: null }); list.reload(); }}
      />

      <Drawer open={detalle != null} onClose={() => setDetalle(null)} title={detalle ? detalle.nombre : ""}>
        {detalle && (
          <>
            <div className="detail-grid">
              <div><span>Documento</span><b>{detalle.documento}</b></div>
              <div><span>Registro</span><b>{shortDate(detalle.fechaRegistro)}</b></div>
              <div><span>Teléfono</span><b>{detalle.telefono ?? "—"}</b></div>
              <div><span>Correo</span><b>{detalle.email ?? "—"}</b></div>
            </div>
            <h3 className="section-title">Compras del último año {compras.data && <small>({compras.data.totalElementos})</small>}</h3>
            <AsyncContent loading={compras.loading} error={compras.error} onRetry={compras.reload} empty={!compras.data?.contenido.length} emptyTitle="Sin compras registradas">
              <table className="data-table compact">
                <thead><tr><th>Venta</th><th>Fecha</th><th>Sucursal</th><th className="num">Total</th><th>Estado</th></tr></thead>
                <tbody>
                  {compras.data?.contenido.map((v) => (
                    <tr key={v.id}>
                      <td>#{v.id}</td>
                      <td className="date-cell">{dateTime(v.fecha)}</td>
                      <td>{v.sucursal.replace("Canasta Verde ", "")}</td>
                      <td className="amount">{money(v.total)}</td>
                      <td><StatusBadge value={v.estado} label={ESTADO_VENTA_LABEL[v.estado]} /></td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </AsyncContent>
          </>
        )}
      </Drawer>
    </div>
  );
}
