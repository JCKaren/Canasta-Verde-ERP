import { Download, Plus, Receipt, RotateCcw } from "lucide-react";
import { useState } from "react";
import { useNavigate, useSearchParams } from "react-router-dom";
import { ventasApi } from "../api/ventas";
import { SucursalSelect, useSucursalEfectiva } from "../components/selects";
import { AsyncContent, Button, Card, ConfirmDialog, Drawer, PageHeader, Pagination, StatusBadge } from "../components/ui";
import { useAuth } from "../context/AuthContext";
import { useToast } from "../context/ToastContext";
import { useApi } from "../hooks/useApi";
import type { EstadoVenta, VentaResponse } from "../types";
import { downloadCsv } from "../utils/csv";
import { addDays, dateTime, money, number, toIsoDate } from "../utils/format";
import { ESTADO_VENTA_LABEL } from "../utils/labels";
import { fetchAllPages } from "../utils/paging";

const PAGE_SIZE = 20;

export default function Sales() {
  const { can } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();
  // Filtros iniciales opcionales desde la URL (p. ej. clic en una barra de "Ventas por sucursal" del dashboard).
  const [params] = useSearchParams();
  const fechaParam = (name: string) => (/^\d{4}-\d{2}-\d{2}$/.test(params.get(name) ?? "") ? params.get(name)! : null);
  const estadoParam = params.get("estado");
  const [desde, setDesde] = useState(fechaParam("desde") ?? toIsoDate(addDays(new Date(), -29)));
  const [hasta, setHasta] = useState(fechaParam("hasta") ?? toIsoDate(new Date()));
  const [sucursal, setSucursal] = useState<number | null>(Number(params.get("sucursal")) || null);
  const [estado, setEstado] = useState<EstadoVenta | "">(estadoParam === "CONFIRMADA" || estadoParam === "ANULADA" ? estadoParam : "");
  const [page, setPage] = useState(0);
  const [selectedId, setSelectedId] = useState<number | null>(null);
  const [confirmOpen, setConfirmOpen] = useState(false);
  const [annulling, setAnnulling] = useState(false);
  const [exporting, setExporting] = useState(false);

  const sucursalId = useSucursalEfectiva(sucursal);
  const rangoValido = !desde || !hasta || desde <= hasta;
  const filtro = { desde, hasta, sucursalId, estado };

  const list = useApi(
    () => ventasApi.buscar({ ...filtro, page, size: PAGE_SIZE, sort: "fecha,desc" }),
    [desde, hasta, sucursalId, estado, page],
    rangoValido,
  );
  const detail = useApi(() => ventasApi.obtener(selectedId!), [selectedId], selectedId != null);

  function changeFilter<T>(setter: (value: T) => void) {
    return (value: T) => {
      setter(value);
      setPage(0);
    };
  }

  async function anular() {
    if (!detail.data) return;
    setAnnulling(true);
    try {
      const result = await ventasApi.anular(detail.data.id);
      detail.setData(result);
      toast.success(`Venta #${result.id} anulada. El stock se devolvió al inventario.`);
      setConfirmOpen(false);
      list.reload();
    } catch (error) {
      toast.error(error);
    } finally {
      setAnnulling(false);
    }
  }

  async function exportar() {
    setExporting(true);
    try {
      const rows = await fetchAllPages((p) => ventasApi.buscar({ ...filtro, page: p, size: 100, sort: "fecha,desc" }));
      downloadCsv(`reporte_ventas_${desde}_${hasta}`, [
        ["Venta", "Fecha", "Sucursal", "Cliente", "Registrada por", "Estado", "Total"],
        ...rows.map((v) => [v.id, v.fecha, v.sucursal, v.cliente ?? "Consumidor final", v.registradaPor, ESTADO_VENTA_LABEL[v.estado], v.total]),
      ]);
      toast.success(`Reporte exportado con ${number(rows.length)} ventas`);
    } catch (error) {
      toast.error(error);
    } finally {
      setExporting(false);
    }
  }

  const venta: VentaResponse | null = detail.data;

  return (
    <div>
      <PageHeader
        eyebrow="TRANSACCIONES"
        title="Ventas"
        description="Consulte las ventas registradas y exporte el reporte de ventas."
      />
      <Card className="list-card">
        <div className="list-toolbar">
          <label className="inline-field">
            <span>Desde</span>
            <input type="date" value={desde} max={hasta} onChange={(e) => changeFilter(setDesde)(e.target.value)} />
          </label>
          <label className="inline-field">
            <span>Hasta</span>
            <input type="date" value={hasta} min={desde} max={toIsoDate(new Date())} onChange={(e) => changeFilter(setHasta)(e.target.value)} />
          </label>
          <SucursalSelect value={sucursal} onChange={changeFilter(setSucursal)} />
          <select value={estado} onChange={(e) => changeFilter(setEstado)(e.target.value as EstadoVenta | "")} aria-label="Estado">
            <option value="">Todos los estados</option>
            <option value="CONFIRMADA">Confirmadas</option>
            <option value="ANULADA">Anuladas</option>
          </select>
          <div className="toolbar-actions">
            <Button variant="secondary" onClick={exportar} loading={exporting} disabled={!list.data?.totalElementos}>
              <Download size={16} /> Exportar CSV
            </Button>
            <Button onClick={() => navigate("/ventas/nueva")}>
              <Plus size={16} /> Nueva venta
            </Button>
          </div>
        </div>
        {!rangoValido && <p className="field-error toolbar-error">La fecha inicial no puede ser posterior a la final.</p>}
        <AsyncContent loading={list.loading} error={list.error} onRetry={list.reload} empty={!list.data?.contenido.length} emptyTitle="No hay ventas" emptyText="No se encontraron ventas con los filtros seleccionados.">
          <div className="table-scroll">
            <table className="data-table">
              <thead>
                <tr><th>N.º venta</th><th>Fecha</th><th>Sucursal</th><th>Cliente</th><th>Registrada por</th><th className="num">Total</th><th>Estado</th><th /></tr>
              </thead>
              <tbody>
                {list.data?.contenido.map((sale) => (
                  <tr key={sale.id}>
                    <td><span className="id-cell"><Receipt size={15} />#{sale.id}</span></td>
                    <td className="date-cell">{dateTime(sale.fecha)}</td>
                    <td>{sale.sucursal}</td>
                    <td>{sale.cliente ?? <span className="muted">Consumidor final</span>}</td>
                    <td>{sale.registradaPor}</td>
                    <td className="amount">{money(sale.total)}</td>
                    <td><StatusBadge value={sale.estado} label={ESTADO_VENTA_LABEL[sale.estado]} /></td>
                    <td><button className="details-button" onClick={() => setSelectedId(sale.id)}>Detalles</button></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </AsyncContent>
        {list.data && (
          <Pagination page={list.data.pagina} size={list.data.tamano} total={list.data.totalElementos} totalPages={list.data.totalPaginas} onChange={setPage} />
        )}
      </Card>

      <Drawer
        open={selectedId != null}
        onClose={() => setSelectedId(null)}
        title={`Venta #${selectedId ?? ""}`}
        footer={
          venta && can("anularVentas") && venta.estado === "CONFIRMADA" ? (
            <Button variant="danger" onClick={() => setConfirmOpen(true)}>
              <RotateCcw size={16} /> Anular venta
            </Button>
          ) : undefined
        }
      >
        <AsyncContent loading={detail.loading} error={detail.error} onRetry={detail.reload}>
          {venta && (
            <div className="sale-detail">
              <div className="receipt-total">
                <div><span>Total</span><strong>{money(venta.total)}</strong></div>
                <StatusBadge value={venta.estado} label={ESTADO_VENTA_LABEL[venta.estado]} />
              </div>
              <div className="detail-grid">
                <div><span>Sucursal</span><b>{venta.sucursal}</b></div>
                <div><span>Fecha</span><b>{dateTime(venta.fecha)}</b></div>
                <div><span>Cliente</span><b>{venta.cliente ?? "Consumidor final"}</b></div>
                <div><span>Registrada por</span><b>{venta.registradaPor}</b></div>
              </div>
              <h3 className="section-title">Productos</h3>
              <table className="data-table compact">
                <thead><tr><th>Producto</th><th className="num">Cant.</th><th className="num">Precio</th><th className="num">Subtotal</th></tr></thead>
                <tbody>
                  {venta.detalles.map((d) => (
                    <tr key={d.productoId}>
                      <td><strong>{d.producto}</strong><br /><code>{d.codigo}</code></td>
                      <td className="num">{d.cantidad}</td>
                      <td className="num">{money(d.precioUnitario)}</td>
                      <td className="amount">{money(d.subtotal)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </AsyncContent>
      </Drawer>

      <ConfirmDialog
        open={confirmOpen}
        title="Anular venta"
        danger
        confirmLabel="Anular venta"
        loading={annulling}
        onClose={() => setConfirmOpen(false)}
        onConfirm={anular}
        message={<p>¿Anular la venta <b>#{venta?.id}</b> por <b>{money(venta?.total)}</b>? Las cantidades vendidas se devolverán al inventario de la sucursal. Esta acción no se puede deshacer.</p>}
      />
    </div>
  );
}
