import { BellRing, ClipboardList, ExternalLink } from "lucide-react";
import { useEffect, useState, type FormEvent } from "react";
import { useNavigate } from "react-router-dom";
import { alertasApi } from "../api/alertas";
import { ApiError } from "../api/client";
import { SucursalSelect, useSucursalEfectiva } from "../components/selects";
import { AsyncContent, Button, Card, FormError, FormField, Modal, PageHeader, StatusBadge, Tabs } from "../components/ui";
import { useToast } from "../context/ToastContext";
import { useApi } from "../hooks/useApi";
import type { AlertaStockResponse, EstadoAlerta } from "../types";
import { dateTime, number, today } from "../utils/format";
import { ESTADO_ALERTA_LABEL } from "../utils/labels";
import { hasErrors, isInteger, type Errors } from "../utils/validation";

export default function Alerts() {
  const navigate = useNavigate();
  const [estado, setEstado] = useState<EstadoAlerta>("ABIERTA");
  const [sucursal, setSucursal] = useState<number | null>(null);
  const [selected, setSelected] = useState<AlertaStockResponse | null>(null);
  const sucursalId = useSucursalEfectiva(sucursal);

  const abiertas = useApi(() => alertasApi.buscar({ estado: "ABIERTA", sucursalId }), [sucursalId]);
  const atendidas = useApi(() => alertasApi.buscar({ estado: "ATENDIDA", sucursalId }), [sucursalId]);
  const current = estado === "ABIERTA" ? abiertas : atendidas;
  const rows = current.data ?? [];

  return (
    <div>
      <PageHeader
        eyebrow="ABASTECIMIENTO"
        title="Alertas de stock"
        description="Productos que quedaron por debajo de su stock mínimo. Genere la orden de compra al proveedor desde la alerta."
      />
      <div className="tabs-row">
      <Tabs
        value={estado}
        onChange={setEstado}
        options={[
          { value: "ABIERTA", label: "Abiertas", count: abiertas.data?.length },
          { value: "ATENDIDA", label: "Atendidas", count: atendidas.data?.length },
        ]}
      />
        <SucursalSelect value={sucursal} onChange={setSucursal} />
      </div>
      <AsyncContent
        loading={current.loading}
        error={current.error}
        onRetry={current.reload}
        empty={!rows.length}
        emptyTitle={estado === "ABIERTA" ? "No hay alertas abiertas" : "No hay alertas atendidas"}
        emptyText={estado === "ABIERTA" ? "Todo el inventario está por encima del mínimo." : undefined}
      >
        <div className="alert-grid">
          {rows.map((item) => (
            <Card className="alert-card" key={item.id}>
              <div className="alert-top">
                <span className="alert-icon"><BellRing size={18} /></span>
                <StatusBadge value={item.estado} label={ESTADO_ALERTA_LABEL[item.estado]} />
              </div>
              <h3>{item.producto}</h3>
              <p>{item.sucursal} · {dateTime(item.fecha)}</p>
              <div className="stock-comparison">
                <div><span>Stock actual</span><strong className={item.stockActual === 0 ? "text-red" : ""}>{number(item.stockActual)}</strong></div>
                <div><span>Mínimo</span><strong>{number(item.stockMinimo)}</strong></div>
                <div><span>Sugerido</span><strong>{number(item.cantidadSugerida)}</strong></div>
              </div>
              {item.ordenCompraId ? (
                <Button variant="outline" onClick={() => navigate(`/ordenes?id=${item.ordenCompraId}`)}>
                  <ExternalLink size={15} /> Ver orden #{item.ordenCompraId}
                </Button>
              ) : item.estado === "ABIERTA" ? (
                <Button onClick={() => setSelected(item)}>
                  <ClipboardList size={16} /> Generar orden de compra
                </Button>
              ) : null}
            </Card>
          ))}
        </div>
      </AsyncContent>

      <GenerarOrdenModal
        alerta={selected}
        onClose={() => setSelected(null)}
        onCreated={(ordenId) => {
          setSelected(null);
          abiertas.reload();
          atendidas.reload();
          navigate(`/ordenes?id=${ordenId}`);
        }}
      />
    </div>
  );
}

function GenerarOrdenModal({ alerta, onClose, onCreated }: { alerta: AlertaStockResponse | null; onClose: () => void; onCreated: (ordenId: number) => void }) {
  const toast = useToast();
  const [cantidad, setCantidad] = useState("");
  const [fechaEsperada, setFechaEsperada] = useState("");
  const [errors, setErrors] = useState<Errors>({});
  const [formError, setFormError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (!alerta) return;
    setCantidad(String(Math.max(alerta.cantidadSugerida, 1)));
    setFechaEsperada("");
    setErrors({});
    setFormError(null);
  }, [alerta]);

  async function submit(event: FormEvent) {
    event.preventDefault();
    if (!alerta) return;
    const next: Errors = {};
    if (!isInteger(cantidad, 1, 10000)) next.cantidad = "La cantidad debe ser un entero entre 1 y 10.000";
    if (fechaEsperada && fechaEsperada < today()) next.fechaEsperada = "La fecha esperada no puede estar en el pasado";
    setErrors(next);
    if (hasErrors(next)) return;
    setSaving(true);
    setFormError(null);
    try {
      const orden = await alertasApi.generarOrden(alerta.id, { cantidad: Number(cantidad), fechaEsperada: fechaEsperada || null });
      toast.success(`Orden de compra #${orden.id} creada en estado pendiente`);
      window.dispatchEvent(new Event("cv:alertas"));
      onCreated(orden.id);
    } catch (err) {
      if (err instanceof ApiError) setErrors(err.fieldErrors());
      setFormError(err instanceof Error ? err.message : "No fue posible crear la orden");
    } finally {
      setSaving(false);
    }
  }

  return (
    <Modal open={Boolean(alerta)} onClose={onClose} title="Generar orden de compra">
      {alerta && (
        <form onSubmit={submit} noValidate>
          <p className="modal-intro">
            <b>{alerta.producto}</b> · {alerta.sucursal}<br />
            Stock {alerta.stockActual} de un mínimo de {alerta.stockMinimo}. La orden se crea al proveedor del producto.
          </p>
          <div className="form-grid">
            <FormField label="Cantidad" required error={errors.cantidad} hint={`Sugerida: ${alerta.cantidadSugerida}`}>
              <input value={cantidad} inputMode="numeric" onChange={(e) => setCantidad(e.target.value)} autoFocus />
            </FormField>
            <FormField label="Fecha esperada" error={errors.fechaEsperada} hint="Opcional: si la deja vacía se usa el tiempo de entrega del proveedor.">
              <input type="date" value={fechaEsperada} min={today()} onChange={(e) => setFechaEsperada(e.target.value)} />
            </FormField>
          </div>
          <FormError message={formError} />
          <div className="modal-actions">
            <Button variant="outline" onClick={onClose} disabled={saving}>Cancelar</Button>
            <Button type="submit" loading={saving}>Crear orden</Button>
          </div>
        </form>
      )}
    </Modal>
  );
}
