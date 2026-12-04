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
import type { ClienteResponse, InventarioResponse, ProductoResponse, VentaResponse } from "../types";
import { dateTime, initials, money, number } from "../utils/format";

const MAX_CANTIDAD = 10000;

type Linea = { productoId: number; nombre: string; codigo: string; precio: number; stock: number; cantidad: number };

function claseStock(agotado: boolean, bajoMinimo: boolean) {
  if (agotado) return "stock-out";
  return bajoMinimo ? "stock-low" : "";
}

type ItemCatalogo = InventarioResponse & { precio: number; imagenUrl?: string | null };

function coincide(item: ItemCatalogo, categoria: string, texto: string) {
  if (categoria !== "Todas" && item.categoria !== categoria) return false;
  return !texto || item.producto.toLowerCase().includes(texto) || item.codigo.toLowerCase().includes(texto);
}

function cantidadValida(line: Linea) {
  return Number.isInteger(line.cantidad) && line.cantidad > 0 && line.cantidad <= line.stock;
}

function esStockInsuficiente(error: unknown): error is ApiError {
  return error instanceof ApiError && error.codigo === "STOCK_INSUFICIENTE";
}

function lineaSinStock(cart: Linea[], mensaje: string) {
  return cart.find((l) => mensaje.includes(`'${l.nombre}'`))?.productoId ?? null;
}

function primeraDefinida(...valores: (number | null | undefined)[]) {
  return valores.find((v) => v != null) ?? null;
}

function armarCatalogo(productos: ProductoResponse[], inventario: InventarioResponse[]): ItemCatalogo[] {
  const porId = new Map(productos.map((p) => [p.id, p]));
  return inventario.flatMap((inv) => {
    const producto = porId.get(inv.productoId);
    return producto ? [{ ...inv, precio: producto.precioVenta, imagenUrl: producto.imagenUrl }] : [];
  });
}

function agregarAlCarrito(cart: Linea[], item: ItemCatalogo): Linea[] {
  if (cart.some((line) => line.productoId === item.productoId)) {
    return cart.map((line) => (line.productoId === item.productoId ? { ...line, cantidad: line.cantidad + 1 } : line));
  }
  return [...cart, { productoId: item.productoId, nombre: item.producto, codigo: item.codigo, precio: item.precio, stock: item.stockActual, cantidad: 1 }];
}

function ProductoCard({ item, enCarrito, onAdd }: Readonly<{ item: ItemCatalogo; enCarrito: number; onAdd: () => void }>) {
  const agotado = item.stockActual <= 0;
  return (
    <button className={`product-card ${agotado ? "is-disabled" : ""}`} onClick={onAdd} disabled={agotado}>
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
}

function ResultadosCliente({ texto, onElegir }: Readonly<{ texto: string; onElegir: (cliente: ClienteResponse) => void }>) {
  const clientes = useApi(() => clientesApi.buscar({ texto, size: 6 }), [texto]);
  if (clientes.loading) return <span>Buscando…</span>;
  if (!clientes.data?.contenido.length) return <span>Sin coincidencias</span>;
  return (
    <>
      {clientes.data.contenido.map((c) => (
        <button key={c.id} onClick={() => onElegir(c)}>
          <strong>{c.nombre}</strong><small>{c.documento}</small>
        </button>
      ))}
    </>
  );
}

function BuscarCliente({ onCliente, onNuevo }: Readonly<{ onCliente: (cliente: ClienteResponse) => void; onNuevo: () => void }>) {
  const [clienteQuery, setClienteQuery] = useState("");
  const debounced = useDebounced(clienteQuery).trim();
  return (
    <div className="customer-search">
      <div className="customer-search-row">
        <UserRound size={17} />
        <input value={clienteQuery} onChange={(e) => setClienteQuery(e.target.value)} placeholder="Cliente (opcional): documento o nombre" />
        <Button variant="outline" size="sm" onClick={onNuevo} title="Nuevo cliente"><UserPlus size={15} /></Button>
      </div>
      {debounced.length >= 2 && (
        <div className="customer-results">
          <ResultadosCliente texto={debounced} onElegir={(c) => { onCliente(c); setClienteQuery(""); }} />
        </div>
      )}
    </div>
  );
}

function ClienteVenta({
  cliente,
  onCliente,
  onNuevo,
}: Readonly<{ cliente: ClienteResponse | null; onCliente: (cliente: ClienteResponse | null) => void; onNuevo: () => void }>) {
  return (
    <div className="cart-customer">
      {cliente ? (
        <>
          <span className="customer-avatar">{initials(cliente.nombre)}</span>
          <div><strong>{cliente.nombre}</strong><small>Doc. {cliente.documento}</small></div>
          <button className="icon-button" onClick={() => onCliente(null)} aria-label="Quitar cliente"><X size={16} /></button>
        </>
      ) : (
        <BuscarCliente onCliente={onCliente} onNuevo={onNuevo} />
      )}
    </div>
  );
}

function CarritoItem({ line, conError, onCantidad }: Readonly<{ line: Linea; conError: boolean; onCantidad: (cantidad: number) => void }>) {
  return (
    <div className={`cart-item ${conError ? "has-error" : ""}`}>
      <div className="cart-item-top">
        <div><strong>{line.nombre}</strong><small>{money(line.precio)} c/u · stock {line.stock}</small></div>
        <button onClick={() => onCantidad(0)} aria-label="Quitar"><Trash2 size={15} /></button>
      </div>
      <div className="cart-item-bottom">
        <div className="quantity">
          <button onClick={() => onCantidad(line.cantidad - 1)} aria-label="Restar"><Minus size={14} /></button>
          <input
            value={line.cantidad}
            inputMode="numeric"
            onChange={(e) => onCantidad(Number(e.target.value.replace(/\D/g, "")) || 0)}
            aria-label="Cantidad"
          />
          <button onClick={() => onCantidad(line.cantidad + 1)} disabled={line.cantidad >= line.stock} aria-label="Sumar"><Plus size={14} /></button>
        </div>
        <b>{money(line.precio * line.cantidad)}</b>
      </div>
    </div>
  );
}

function AvisoAlertas({ venta, puedeVerAlertas, onCerrar }: Readonly<{ venta: VentaResponse; puedeVerAlertas: boolean; onCerrar: () => void }>) {
  return (
    <div className="alert-notice">
      <BellRing size={18} />
      <div>
        <strong>Estos productos quedaron por debajo del stock mínimo</strong>
        <ul>{venta.alertasGeneradas.map((a) => <li key={a.id}>{a.producto}: {a.stockActual} (mínimo {a.stockMinimo})</li>)}</ul>
        {puedeVerAlertas ? (
          <Link to="/alertas" onClick={onCerrar}>Ver alertas de stock</Link>
        ) : (
          <small>El administrador de la sucursal recibirá la alerta de reposición.</small>
        )}
      </div>
    </div>
  );
}

function Recibo({ venta, puedeVerAlertas, onCerrar }: Readonly<{ venta: VentaResponse; puedeVerAlertas: boolean; onCerrar: () => void }>) {
  return (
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
      {venta.alertasGeneradas.length > 0 && <AvisoAlertas venta={venta} puedeVerAlertas={puedeVerAlertas} onCerrar={onCerrar} />}
      <Button onClick={onCerrar}>Nueva venta</Button>
    </div>
  );
}

function Catalogo({
  catalogo,
  cart,
  loading,
  error,
  onRetry,
  onAdd,
  selectorSucursal,
}: Readonly<{
  catalogo: ItemCatalogo[];
  cart: Linea[];
  loading: boolean;
  error: unknown;
  onRetry: () => void;
  onAdd: (item: ItemCatalogo) => void;
  selectorSucursal: ReactNode;
}>) {
  const [query, setQuery] = useState("");
  const [categoria, setCategoria] = useState("Todas");
  const categorias = useMemo(() => ["Todas", ...Array.from(new Set(catalogo.map((p) => p.categoria))).sort((a, b) => a.localeCompare(b, "es"))], [catalogo]);
  const visibles = catalogo.filter((item) => coincide(item, categoria, query.trim().toLowerCase()));
  const enCarrito = (item: ItemCatalogo) => cart.find((line) => line.productoId === item.productoId)?.cantidad ?? 0;
  return (
    <section>
      <div className="pos-toolbar">
        <SearchInput value={query} onChange={setQuery} placeholder="Buscar producto por nombre o código…" />
        {selectorSucursal}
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
          loading={loading}
          error={error}
          onRetry={onRetry}
          empty={!visibles.length}
          emptyTitle="No hay productos"
          emptyText="No hay productos activos con inventario en esta sucursal para esta búsqueda."
        >
          <div className="product-grid">
            {visibles.map((item) => (
              <ProductoCard key={item.id} item={item} enCarrito={enCarrito(item)} onAdd={() => onAdd(item)} />
            ))}
          </div>
        </AsyncContent>
      </div>
    </section>
  );
}

function PanelCarrito({
  cart,
  cliente,
  onCliente,
  onNuevoCliente,
  lineError,
  onCantidad,
  onVaciar,
  saving,
  puedeConfirmar,
  onConfirmar,
}: Readonly<{
  cart: Linea[];
  cliente: ClienteResponse | null;
  onCliente: (cliente: ClienteResponse | null) => void;
  onNuevoCliente: () => void;
  lineError: number | null;
  onCantidad: (productoId: number, cantidad: number) => void;
  onVaciar: () => void;
  saving: boolean;
  puedeConfirmar: boolean;
  onConfirmar: () => void;
}>) {
  const total = cart.reduce((sum, line) => sum + line.precio * line.cantidad, 0);
  const unidades = cart.reduce((sum, line) => sum + line.cantidad, 0);
  return (
    <aside className="cart-panel">
      <div className="cart-heading">
        <div><ShoppingCart size={19} /><h2>Venta actual</h2></div>
        {cart.length > 0 && <button onClick={onVaciar}>Vaciar</button>}
      </div>

      <ClienteVenta cliente={cliente} onCliente={onCliente} onNuevo={onNuevoCliente} />

      <div className="cart-items">
        {cart.length === 0 && <p className="cart-empty">Agregue productos desde el catálogo.</p>}
        {cart.map((line) => (
          <CarritoItem key={line.productoId} line={line} conError={lineError === line.productoId} onCantidad={(cantidad) => onCantidad(line.productoId, cantidad)} />
        ))}
      </div>

      <div className="cart-summary">
        <div><span>Productos</span><b>{number(unidades)} und.</b></div>
        <div className="cart-total"><span>Total</span><strong>{money(total)}</strong></div>
        <Button disabled={!puedeConfirmar} loading={saving} onClick={onConfirmar}>Confirmar venta</Button>
        <small>Al confirmar se descuentan las existencias del inventario de la sucursal.</small>
      </div>
    </aside>
  );
}

export default function PointOfSale() {
  const { user, restringido, can } = useAuth();
  const toast = useToast();
  const sucursales = useSucursales(true);
  const [sucursalElegida, setSucursalElegida] = useState<number | null>(null);
  const sucursalId = restringido ? (user?.sucursalId ?? null) : primeraDefinida(sucursalElegida, sucursales[0]?.id);

  const [cart, setCart] = useState<Linea[]>([]);
  const [cliente, setCliente] = useState<ClienteResponse | null>(null);
  const [clienteModal, setClienteModal] = useState(false);
  const [saving, setSaving] = useState(false);
  const [lineError, setLineError] = useState<number | null>(null);
  const [venta, setVenta] = useState<VentaResponse | null>(null);

  const productos = useApi(() => productosApi.buscar({ activo: true }), []);
  const inventario = useApi(() => inventariosApi.buscar({ sucursalId }), [sucursalId], sucursalId != null);

  // El carrito pertenece a una sucursal: si cambia, se vacía.
  useEffect(() => setCart([]), [sucursalId]);

  // Catálogo vendible = productos activos con registro de inventario en la sucursal.
  const catalogo = useMemo(() => armarCatalogo(productos.data ?? [], inventario.data ?? []), [productos.data, inventario.data]);



  function add(item: ItemCatalogo) {
    setLineError(null);
    const enCarrito = cart.find((line) => line.productoId === item.productoId)?.cantidad ?? 0;
    if (enCarrito >= item.stockActual) {
      toast.error(`Solo hay ${item.stockActual} unidades de ${item.producto}`);
      return;
    }
    setCart((current) => agregarAlCarrito(current, item));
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
    if (!cart.every(cantidadValida)) {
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
      if (esStockInsuficiente(error)) {
        setLineError(lineaSinStock(cart, error.message));
        inventario.reload();
      }
    } finally {
      setSaving(false);
    }
  }


  return (
    <div>
      <PageHeader
        title="Nueva venta"
      />
      <div className="pos-layout">
        <Catalogo
          catalogo={catalogo}
          cart={cart}
          loading={productos.loading || inventario.loading}
          error={productos.error ?? inventario.error}
          onRetry={() => { productos.reload(); inventario.reload(); }}
          onAdd={add}
          selectorSucursal={restringido ? null : <SucursalSelect value={sucursalId} onChange={setSucursalElegida} allowAll={false} />}
        />

        <PanelCarrito
          cart={cart}
          cliente={cliente}
          onCliente={setCliente}
          onNuevoCliente={() => setClienteModal(true)}
          lineError={lineError}
          onCantidad={setCantidad}
          onVaciar={() => setCart([])}
          saving={saving}
          puedeConfirmar={cart.length > 0 && sucursalId != null}
          onConfirmar={confirmar}
        />
      </div>

      <CustomerFormModal
        open={clienteModal}
        onClose={() => setClienteModal(false)}
        onSaved={(nuevo) => { setCliente(nuevo); setClienteModal(false); }}
      />

      <Modal open={Boolean(venta)} onClose={() => setVenta(null)} title="Venta registrada">
        {venta && <Recibo venta={venta} puedeVerAlertas={can("abastecimiento")} onCerrar={() => setVenta(null)} />}
      </Modal>
    </div>
  );
}
