import { BellRing, CheckCircle2, Minus, Plus, ShoppingCart, Trash2, UserPlus, UserRound, X } from "lucide-react";
import { useEffect, useMemo, useState, type ReactNode } from "react";
import { Link } from "react-router-dom";
import { ApiError } from "../api/client";
import { clientesApi } from "../api/clientes";
import { inventariosApi } from "../api/inventarios";
import { productosApi } from "../api/productos";
import { ProductThumb } from "../components/ProductImage";
import { ventasApi } from "../api/ventas";
import CustomerFormModal from "../components/CustomerForm";
import { SucursalSelect } from "../components/selects";
import { AsyncContent, Button, Modal, PageHeader, SearchInput } from "../components/ui";
import { useAuth } from "../context/AuthContext";
import { useToast } from "../context/ToastContext";
import { useApi, useDebounced, useSucursales } from "../hooks/useApi";
import type { ClienteResponse, VentaResponse } from "../types";
import { dateTime, initials, money, number } from "../utils/format";

const MAX_CANTIDAD = 10000;

type Linea = { productoId: number; nombre: string; codigo: string; precio: number; stock: number; cantidad: number };

function claseStock(agotado: boolean, bajoMinimo: boolean) {
  if (agotado) return "stock-out";
  return bajoMinimo ? "stock-low" : "";
}

export default function PointOfSale() {
  const { user, restringido, can } = useAuth();
  const toast = useToast();
  const sucursales = useSucursales(true);
  const [sucursalElegida, setSucursalElegida] = useState<number | null>(null);
  const sucursalId = restringido ? (user?.sucursalId ?? null) : (sucursalElegida ?? sucursales[0]?.id ?? null);
  const sucursalNombre = restringido ? user?.sucursal : sucursales.find((s) => s.id === sucursalId)?.nombre;

  const [query, setQuery] = useState("");
  const [categoria, setCategoria] = useState("Todas");
  const [cart, setCart] = useState<Linea[]>([]);
  const [cliente, setCliente] = useState<ClienteResponse | null>(null);
  const [clienteQuery, setClienteQuery] = useState("");
  const [clienteModal, setClienteModal] = useState(false);
  const [saving, setSaving] = useState(false);
  const [lineError, setLineError] = useState<number | null>(null);
  const [venta, setVenta] = useState<VentaResponse | null>(null);

  const productos = useApi(() => productosApi.buscar({ activo: true }), []);
  const inventario = useApi(() => inventariosApi.buscar({ sucursalId }), [sucursalId], sucursalId != null);
  const debouncedCliente = useDebounced(clienteQuery);
  const clientes = useApi(() => clientesApi.buscar({ texto: debouncedCliente, size: 6 }), [debouncedCliente], debouncedCliente.trim().length >= 2);

  // El carrito pertenece a una sucursal: si cambia, se vacía.
  useEffect(() => setCart([]), [sucursalId]);

  // Catálogo vendible = productos activos con registro de inventario en la sucursal.
  const catalogo = useMemo(() => {
    const precios = new Map((productos.data ?? []).map((p) => [p.id, p]));
    return (inventario.data ?? [])
      .filter((inv) => precios.has(inv.productoId))
      .map((inv) => ({ ...inv, precio: precios.get(inv.productoId)!.precioVenta, imagenUrl: precios.get(inv.productoId)!.imagenUrl }));
  }, [productos.data, inventario.data]);

  const categorias = useMemo(() => ["Todas", ...Array.from(new Set(catalogo.map((p) => p.categoria))).sort((a, b) => a.localeCompare(b, "es"))], [catalogo]);
  const visibles = catalogo.filter((item) => {
    const text = query.trim().toLowerCase();
    return (
      (categoria === "Todas" || item.categoria === categoria) &&
      (!text || item.producto.toLowerCase().includes(text) || item.codigo.toLowerCase().includes(text))
    );
  });

  const total = cart.reduce((sum, line) => sum + line.precio * line.cantidad, 0);
  const unidades = cart.reduce((sum, line) => sum + line.cantidad, 0);

  function add(item: (typeof catalogo)[number]) {
    setLineError(null);
    setCart((current) => {
      const existing = current.find((line) => line.productoId === item.productoId);
      if (existing) {
        if (existing.cantidad >= item.stockActual) {
          toast.error(`Solo hay ${item.stockActual} unidades de ${item.producto}`);
          return current;
        }
        return current.map((line) => (line.productoId === item.productoId ? { ...line, cantidad: line.cantidad + 1 } : line));
      }
      return [...current, { productoId: item.productoId, nombre: item.producto, codigo: item.codigo, precio: item.precio, stock: item.stockActual, cantidad: 1 }];
    });
  }

  function setCantidad(productoId: number, cantidad: number) {
    setLineError(null);
    setCart((current) =>
      current
        .map((line) => (line.productoId === productoId ? { ...line, cantidad: Math.min(Math.max(0, cantidad), line.stock, MAX_CANTIDAD) } : line))
        .filter((line) => line.cantidad > 0),
    );
  }

  async function confirmar() {
    if (!sucursalId || !cart.length) return;
    if (cart.some((line) => !Number.isInteger(line.cantidad) || line.cantidad <= 0 || line.cantidad > line.stock)) {
      toast.error("Revise las cantidades: deben ser enteras, mayores que cero y no superar el stock");
      return;
    }
    setSaving(true);
    try {
      const result = await ventasApi.registrar({
        sucursalId,
        clienteId: cliente?.id ?? null,
        items: cart.map((line) => ({ productoId: line.productoId, cantidad: line.cantidad })),
      });
      setVenta(result);
      if (result.alertasGeneradas?.length) window.dispatchEvent(new Event("cv:alertas"));
      setCart([]);
      setCliente(null);
      inventario.reload();
    } catch (error) {
      toast.error(error);
      if (error instanceof ApiError && error.codigo === "STOCK_INSUFICIENTE") {
        const line = cart.find((l) => error.message.includes(`'${l.nombre}'`));
        setLineError(line?.productoId ?? null);
        inventario.reload();
      }
    } finally {
      setSaving(false);
    }
  }


  let resultadosCliente: ReactNode = <span>Sin coincidencias</span>;
  if (clientes.loading) {
    resultadosCliente = <span>Buscando…</span>;
  } else if (clientes.data?.contenido.length) {
    resultadosCliente = clientes.data.contenido.map((c) => (
      <button key={c.id} onClick={() => { setCliente(c); setClienteQuery(""); }}>
        <strong>{c.nombre}</strong><small>{c.documento}</small>
      </button>
    ));
  }
  return (
    <div>
      <PageHeader
        title="Nueva venta"
      />
      <div className="pos-layout">
        <section>
          <div className="pos-toolbar">
            <SearchInput value={query} onChange={setQuery} placeholder="Buscar producto por nombre o código…" />
            {!restringido && <SucursalSelect value={sucursalId} onChange={setSucursalElegida} allowAll={false} />}
          </div>
          <div className="pos-catalog">
          <nav className="category-tabs" aria-label="Filtrar por categoría">
            {categorias.map((item) => (
              <button className={categoria === item ? "active" : ""} key={item} onClick={() => setCategoria(item)}>
                {item}
              </button>
            ))}
          </nav>
          <AsyncContent
            loading={productos.loading || inventario.loading}
            error={productos.error || inventario.error}
            onRetry={() => { productos.reload(); inventario.reload(); }}
            empty={!visibles.length}
            emptyTitle="No hay productos"
            emptyText="No hay productos activos con inventario en esta sucursal para esta búsqueda."
          >
            <div className="product-grid">
              {visibles.map((item) => {
                const enCarrito = cart.find((line) => line.productoId === item.productoId)?.cantidad ?? 0;
                const agotado = item.stockActual <= 0;
                return (
                  <button className={`product-card ${agotado ? "is-disabled" : ""}`} key={item.id} onClick={() => add(item)} disabled={agotado}>
                    <span className="product-visual"><ProductThumb src={item.imagenUrl} alt={item.producto} /></span>
                    <code>{item.codigo}</code>
                    <strong>{item.producto}</strong>
                    <b>{money(item.precio)}</b>
                    <small className={claseStock(agotado, item.bajoMinimo)}>
                      {agotado ? "Sin existencias" : `${number(item.stockActual - enCarrito)} disponibles`}
                    </small>
                    {enCarrito > 0 && <i className="cart-count">{enCarrito}</i>}
                  </button>
                );
              })}
            </div>
          </AsyncContent>
          </div>
        </section>

        <aside className="cart-panel">
          <div className="cart-heading">
            <div><ShoppingCart size={19} /><h2>Venta actual</h2></div>
            {cart.length > 0 && <button onClick={() => setCart([])}>Vaciar</button>}
          </div>

          <div className="cart-customer">
            {cliente ? (
              <>
                <span className="customer-avatar">{initials(cliente.nombre)}</span>
                <div><strong>{cliente.nombre}</strong><small>Doc. {cliente.documento}</small></div>
                <button className="icon-button" onClick={() => setCliente(null)} aria-label="Quitar cliente"><X size={16} /></button>
              </>
            ) : (
              <div className="customer-search">
                <div className="customer-search-row">
                  <UserRound size={17} />
                  <input value={clienteQuery} onChange={(e) => setClienteQuery(e.target.value)} placeholder="Cliente (opcional): documento o nombre" />
                  <Button variant="outline" size="sm" onClick={() => setClienteModal(true)} title="Nuevo cliente"><UserPlus size={15} /></Button>
                </div>
                {debouncedCliente.trim().length >= 2 && (
                  <div className="customer-results">
                    {resultadosCliente}
                  </div>
                )}
              </div>
            )}
          </div>

          <div className="cart-items">
            {cart.length === 0 && <p className="cart-empty">Agregue productos desde el catálogo.</p>}
            {cart.map((line) => (
              <div className={`cart-item ${lineError === line.productoId ? "has-error" : ""}`} key={line.productoId}>
                <div className="cart-item-top">
                  <div><strong>{line.nombre}</strong><small>{money(line.precio)} c/u · stock {line.stock}</small></div>
                  <button onClick={() => setCantidad(line.productoId, 0)} aria-label="Quitar"><Trash2 size={15} /></button>
                </div>
                <div className="cart-item-bottom">
                  <div className="quantity">
                    <button onClick={() => setCantidad(line.productoId, line.cantidad - 1)} aria-label="Restar"><Minus size={14} /></button>
                    <input
                      value={line.cantidad}
                      inputMode="numeric"
                      onChange={(e) => setCantidad(line.productoId, Number(e.target.value.replace(/\D/g, "")) || 0)}
                      aria-label="Cantidad"
                    />
                    <button onClick={() => setCantidad(line.productoId, line.cantidad + 1)} disabled={line.cantidad >= line.stock} aria-label="Sumar"><Plus size={14} /></button>
                  </div>
                  <b>{money(line.precio * line.cantidad)}</b>
                </div>
              </div>
            ))}
          </div>

          <div className="cart-summary">
            <div><span>Productos</span><b>{number(unidades)} und.</b></div>
            <div className="cart-total"><span>Total</span><strong>{money(total)}</strong></div>
            <Button disabled={!cart.length || !sucursalId} loading={saving} onClick={confirmar}>Confirmar venta</Button>
            <small>Al confirmar se descuentan las existencias del inventario de la sucursal.</small>
          </div>
        </aside>
      </div>

      <CustomerFormModal
        open={clienteModal}
        onClose={() => setClienteModal(false)}
        onSaved={(nuevo) => { setCliente(nuevo); setClienteModal(false); }}
      />

      <Modal open={Boolean(venta)} onClose={() => setVenta(null)} title="Venta registrada">
        {venta && (
          <div className="success-receipt">
            <span className="success-icon"><CheckCircle2 size={28} /></span>
            <h3>¡Venta exitosa!</h3>
            <p>Venta <b>#{venta.id}</b> · {venta.sucursal}</p>
            <strong>{money(venta.total)}</strong>
            <small>{dateTime(venta.fecha)} · {venta.cliente ?? "Consumidor final"}</small>
            <table className="data-table compact receipt-table">
              <tbody>
                {venta.detalles.map((d) => (
                  <tr key={d.productoId}><td>{d.cantidad} × {d.producto}</td><td className="amount">{money(d.subtotal)}</td></tr>
                ))}
              </tbody>
            </table>
            {venta.alertasGeneradas.length > 0 && (
              <div className="alert-notice">
                <BellRing size={18} />
                <div>
                  <strong>Estos productos quedaron por debajo del stock mínimo</strong>
                  <ul>{venta.alertasGeneradas.map((a) => <li key={a.id}>{a.producto}: {a.stockActual} (mínimo {a.stockMinimo})</li>)}</ul>
                  {can("abastecimiento") ? (
                    <Link to="/alertas" onClick={() => setVenta(null)}>Ver alertas de stock</Link>
                  ) : (
                    <small>El administrador de la sucursal recibirá la alerta de reposición.</small>
                  )}
                </div>
              </div>
            )}
            <Button onClick={() => setVenta(null)}>Nueva venta</Button>
          </div>
        )}
      </Modal>
    </div>
  );
}
