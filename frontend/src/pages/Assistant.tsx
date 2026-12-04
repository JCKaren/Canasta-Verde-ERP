import { ArrowLeftRight, Bot, CircleAlert, ClipboardList, Send, Sparkles } from "lucide-react";
import { Fragment, useEffect, useRef, useState, type FormEvent, type ReactNode } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { ApiError } from "../api/client";
import {
  IA_NO_DISPONIBLE,
  iaApi,
  type AnalisisComercialResponse,
  type AnalisisIa,
  type AnalisisInventarioResponse,
  type MensajeChat,
  type RecomendacionReposicion,
  type Tendencia,
  type TendenciaProducto,
} from "../api/ia";
import { CategoriaSelect, SucursalSelect } from "../components/selects";
import { AiLabel, Button, Card, ConfirmDialog, EmptyState, PageHeader, StatCard, StatusBadge, Tabs, TrendPill } from "../components/ui";
import { useAuth } from "../context/AuthContext";
import { useToast } from "../context/ToastContext";
import type { OrdenCompraResponse } from "../types";
import { addDays, initials, money, number, percent, shortDate, toIsoDate } from "../utils/format";

type Vista = "chat" | "inventario" | "comercial";

const SUGERENCIAS = [
  "¿Cuáles fueron las ventas de este mes?",
  "¿Qué productos están bajo el mínimo?",
  "¿Qué proveedor entrega con más retraso?",
];

const TENDENCIA_LABEL: Record<Tendencia, string> = {
  CRECIENTE: "En alza",
  ESTABLE: "Estable",
  DECRECIENTE: "En baja",
  NUEVO: "Nuevo",
  SIN_VENTAS: "Sin ventas",
};

const PRIORIDAD_LABEL = { ALTA: "Alta", MEDIA: "Media", BAJA: "Baja" } as const;

/** Mensaje comprensible y sin trazas cuando la IA o el servidor fallan (RNF-08). */
function iaError(error: unknown) {
  if (error instanceof ApiError) {
    if (error.status === 0 || error.status === 404 || error.status >= 500) return IA_NO_DISPONIBLE;
    return error.message;
  }
  return IA_NO_DISPONIBLE;
}

function vistaInicial(completo: boolean, solicitada: string | null): Vista {
  if (!completo) return "inventario";
  if (solicitada === "chat" || solicitada === "inventario" || solicitada === "comercial") return solicitada;
  return "chat";
}

/**
 * Asistente IA. Según los requisitos: el gerente usa el chatbot y los dos agentes;
 * el comprador usa el agente de inventario, porque aprueba los borradores de orden que este genera.
 */
export default function Assistant() {
  const { can } = useAuth();
  const completo = can("asistenteIa");
  // El dashboard enlaza a una pestaña concreta con ?vista=chat|inventario|comercial
  const [params] = useSearchParams();
  const solicitada = params.get("vista");
  const [vista, setVista] = useState<Vista>(vistaInicial(completo, solicitada));

  return (
    <div>
      <PageHeader
        title="Asistente IA"
      />
      {completo && (
        <div className="tabs-row">
          <Tabs<Vista>
            value={vista}
            onChange={setVista}
            options={[
              { value: "chat", label: "Chatbot" },
              { value: "inventario", label: "Agente de inventario" },
              { value: "comercial", label: "Agente comercial" },
            ]}
          />
        </div>
      )}
      {/* Las vistas se ocultan en lugar de desmontarse para conservar la conversación y los análisis. */}
      {completo && <div hidden={vista !== "chat"}><Chatbot /></div>}
      <div hidden={vista !== "inventario"}><AgenteInventarioPanel /></div>
      {completo && <div hidden={vista !== "comercial"}><AgenteComercialPanel /></div>}
    </div>
  );
}

// ---------- Texto redactado por la IA ----------

/** Muestra el texto del modelo con párrafos, viñetas ("- " o "* ") y negritas (**texto**). */
function TextoIa({ texto }: Readonly<{ texto: string }>) {
  const bloques: ReactNode[] = [];
  let lista: { clave: number; texto: string }[] = [];
  let siguienteClave = 0;
  const negritas = (linea: string) => {
    let posicion = 0;
    return linea.split(/(\*\*[^*]+\*\*)/g).map((parte) => {
      const clave = posicion;
      posicion += parte.length;
      return parte.startsWith("**") && parte.endsWith("**") ? <b key={clave}>{parte.slice(2, -2)}</b> : <Fragment key={clave}>{parte}</Fragment>;
    });
  };
  const cerrarLista = () => {
    if (lista.length) bloques.push(<ul key={`l${bloques.length}`}>{lista.map((item) => <li key={item.clave}>{negritas(item.texto)}</li>)}</ul>);
    lista = [];
  };
  texto.split("\n").forEach((cruda) => {
    const linea = cruda.trim();
    if (!linea) return cerrarLista();
    const vineta = /^([-*•]|\d+[.)])\s(.*)$/.exec(linea);
    if (vineta) {
      siguienteClave += 1;
      lista.push({ clave: siguienteClave, texto: vineta[2].trim() });
      return;
    }
    cerrarLista();
    const titulo = /^#{1,4}\s(.*)$/.exec(linea);
    bloques.push(titulo ? <h4 key={`h${bloques.length}`}>{negritas(titulo[1].trim())}</h4> : <p key={`p${bloques.length}`}>{negritas(linea)}</p>);
  });
  cerrarLista();
  return <div className="ia-text">{bloques}</div>;
}

function AnalisisCard({ analisis, titulo }: Readonly<{ analisis: AnalisisIa; titulo: string }>) {
  return (
    <Card className="ia-analysis">
      <div className="ia-analysis-head">
        <h3><Sparkles size={16} /> {titulo}</h3>
        {analisis.iaDisponible && <AiLabel texto={analisis.etiqueta} />}
      </div>
      {analisis.iaDisponible ? (
        <TextoIa texto={analisis.texto} />
      ) : (
        <p className="ia-unavailable"><CircleAlert size={15} /> {analisis.texto}</p>
      )}
    </Card>
  );
}

function Criterios({ criterios }: Readonly<{ criterios: string[] }>) {
  if (!criterios.length) return null;
  return (
    <Card className="ia-section">
      <h3 className="section-title">Criterios del agente</h3>
      <ul className="ia-criteria">{criterios.map((c) => <li key={c}>{c}</li>)}</ul>
    </Card>
  );
}

function TendenciaBadge({ tendencia, variacion }: Readonly<{ tendencia: Tendencia; variacion?: number | null }>) {
  return (
    <span className="trend-cell">
      <StatusBadge value={tendencia} label={TENDENCIA_LABEL[tendencia]} />
      {variacion != null && <small>{variacion > 0 ? "+" : ""}{percent(variacion)}</small>}
    </span>
  );
}

// ---------- Chatbot (RF-12, RF-13) ----------

type Mensaje = { id: number; from: "user" | "bot"; text: string; error?: boolean; etiqueta?: string; herramientas?: string[] };

let ultimoMensaje = 0;
function nuevoMensaje(datos: Omit<Mensaje, "id">): Mensaje {
  ultimoMensaje += 1;
  return { id: ultimoMensaje, ...datos };
}

function MetaMensaje({ mensaje }: Readonly<{ mensaje: Mensaje }>) {
  return (
    <div className="chat-meta">
      <AiLabel texto={mensaje.etiqueta} />
      {!!mensaje.herramientas?.length && (
        <small title="Funciones del ERP que consultó el asistente">
          Consultó: {mensaje.herramientas.map((h) => h.replace(/_/g, " ")).join(", ")}
        </small>
      )}
    </div>
  );
}

function MensajeChatItem({ mensaje, enriquecido, iniciales }: Readonly<{ mensaje: Mensaje; enriquecido: boolean; iniciales: string }>) {
  return (
    <div className={`chat-message ${mensaje.from} ${mensaje.error ? "is-error" : ""}`}>
      <span>{mensaje.from === "bot" ? <Bot size={16} /> : iniciales}</span>
      <div>
        {enriquecido ? (
          <>
            <div className="chat-bubble"><TextoIa texto={mensaje.text} /></div>
            <MetaMensaje mensaje={mensaje} />
          </>
        ) : (
          <p>{mensaje.error && <CircleAlert size={14} />} {mensaje.text}</p>
        )}
      </div>
    </div>
  );
}

function Chatbot() {
  const { user } = useAuth();
  const [messages, setMessages] = useState<Mensaje[]>(() => [
    nuevoMensaje({ from: "bot", text: "Puedo responder preguntas sobre ventas, inventario, proveedores y KPI usando los datos del ERP. Si no tengo datos para responder, se lo diré." }),
  ]);
  const [text, setText] = useState("");
  const [sending, setSending] = useState(false);
  const endRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    endRef.current?.scrollIntoView({ behavior: "smooth", block: "nearest" });
  }, [messages, sending]);

  function enviar(value = text) {
    send(value).catch(() => undefined);
  }

  async function send(value = text) {
    const pregunta = value.trim();
    if (!pregunta || sending) return;
    // Historial para preguntas de seguimiento ("¿y en Bello?"): últimos 20 mensajes válidos, sin el saludo.
    const historial: MensajeChat[] = messages
      .slice(1)
      .filter((m) => !m.error)
      .slice(-20)
      .map((m) => ({ rol: m.from === "user" ? "usuario" : "asistente", texto: m.text.slice(0, 4000) }));
    setMessages((m) => [...m, nuevoMensaje({ from: "user", text: pregunta })]);
    setText("");
    setSending(true);
    try {
      const r = await iaApi.chat(pregunta, historial);
      setMessages((m) => [...m, nuevoMensaje({ from: "bot", text: r.respuesta, etiqueta: r.etiqueta, herramientas: r.herramientasUsadas })]);
    } catch (error) {
      setMessages((m) => [...m, nuevoMensaje({ from: "bot", text: iaError(error), error: true })]);
    } finally {
      setSending(false);
    }
  }

  return (
    <Card className="chat-card chat-full">
      <div className="chat-head">
        <span><Bot size={20} /></span>
        <div><h2>Asistente de Canasta Verde</h2><small>Responde consultando las funciones del ERP</small></div>
      </div>
      <div className="chat-messages">
        {messages.map((m, i) => (
          <MensajeChatItem key={m.id} mensaje={m} enriquecido={m.from === "bot" && !m.error && i > 0} iniciales={initials(user?.nombre)} />
        ))}
        {sending && <div className="chat-message bot"><span><Bot size={16} /></span><div><p className="typing">Consultando el ERP…</p></div></div>}
        <div ref={endRef} />
      </div>
      <div className="quick-prompts">
        {SUGERENCIAS.map((s) => <button key={s} onClick={() => enviar(s)} disabled={sending}>{s}</button>)}
      </div>
      <form className="chat-input" onSubmit={(e: FormEvent) => { e.preventDefault(); enviar(); }}>
        <input value={text} maxLength={1000} onChange={(e) => setText(e.target.value)} placeholder="Escriba una pregunta sobre la operación…" aria-label="Pregunta" />
        <button type="submit" disabled={!text.trim() || sending} aria-label="Enviar"><Send size={18} /></button>
      </form>
    </Card>
  );
}

// ---------- Agente de inventario (RF-14, RF-16, RF-17) ----------

function plural(n: number, singular: string, pluralTexto: string) {
  return `${n} ${n === 1 ? singular : pluralTexto}`;
}

function cantidadValida(cantidades: Record<number, string>, rec: RecomendacionReposicion) {
  const valor = Number(cantidades[rec.inventarioId]);
  return Number.isInteger(valor) && valor >= 1 && valor <= 10000;
}

function EstadoAgente({ inactivo, error, titulo, texto }: Readonly<{ inactivo: boolean; error: string | null; titulo: string; texto: string }>) {
  if (error) return <p className="agent-error"><CircleAlert size={15} /> {error}</p>;
  if (inactivo) return <EmptyState title={titulo} text={texto} />;
  return null;
}

function InteraccionAgentes({ interaccion }: Readonly<{ interaccion: NonNullable<AnalisisInventarioResponse["interaccion"]> }>) {
  return (
    <p className="ia-interaction">
      <ArrowLeftRight size={15} />
      <span>
        Consultó al <b>{interaccion.agenteConsultado}</b>: {interaccion.consulta}{" "}
        ({shortDate(interaccion.fechaInicio)} – {shortDate(interaccion.fechaFin)}).{" "}
        {number(interaccion.productosConTendencia)} productos con tendencia: {number(interaccion.productosEnAlza)} en alza y {number(interaccion.productosEnBaja)} en baja.
      </span>
    </p>
  );
}

function OrdenesCreadas({ ordenes }: Readonly<{ ordenes: OrdenCompraResponse[] }>) {
  return (
    <div className="ia-success">
      <ClipboardList size={16} />
      <span>Borradores creados en estado <b>Pendiente</b>; deben aprobarse en Órdenes de compra:</span>
      {ordenes.map((o) => <Link key={o.id} to={`/ordenes?id=${o.id}`}>OC-{o.id} · {o.proveedor}</Link>)}
    </div>
  );
}

function FilaRecomendacion({
  rec,
  elegida,
  cantidad,
  valida,
  onToggle,
  onCantidad,
}: Readonly<{ rec: RecomendacionReposicion; elegida: boolean; cantidad: string; valida: boolean; onToggle: () => void; onCantidad: (valor: string) => void }>) {
  return (
    <tr className={elegida ? "is-selected" : ""}>
      <td className="check-cell">
        <input type="checkbox" aria-label={`Seleccionar ${rec.producto} en ${rec.sucursal}`} checked={elegida} onChange={onToggle} />
      </td>
      <td><StatusBadge value={rec.prioridad} label={PRIORIDAD_LABEL[rec.prioridad]} /></td>
      <td className="reco-product">
        <strong>{rec.producto}</strong> <code>{rec.codigo}</code>
        <small>{rec.motivo}</small>
      </td>
      <td>{rec.sucursal}</td>
      <td>{rec.proveedor}</td>
      <td className={`num ${rec.stockActual <= 0 ? "text-red" : ""}`}>{number(rec.stockActual)} / {number(rec.stockMinimo)}</td>
      <td><TendenciaBadge tendencia={rec.tendenciaVentas} variacion={rec.variacionVentasPorcentaje} /></td>
      <td className="num"><span className="score" style={{ ["--score" as string]: `${rec.puntaje}%` }}>{rec.puntaje}</span></td>
      <td className="num">
        <input
          className={`qty-input ${valida ? "" : "has-error"}`}
          type="number"
          min={1}
          max={10000}
          step={1}
          value={cantidad}
          onChange={(e) => onCantidad(e.target.value)}
          aria-label={`Cantidad a pedir de ${rec.producto}`}
        />
      </td>
    </tr>
  );
}

function TablaRecomendaciones({
  recomendaciones,
  seleccion,
  onSeleccion,
  cantidades,
  onCantidades,
}: Readonly<{
  recomendaciones: RecomendacionReposicion[];
  seleccion: Set<number>;
  onSeleccion: (seleccion: Set<number>) => void;
  cantidades: Record<number, string>;
  onCantidades: (cambio: (actual: Record<number, string>) => Record<number, string>) => void;
}>) {
  if (recomendaciones.length === 0) {
    return <EmptyState title="Sin recomendaciones" text="No hay productos bajo el stock mínimo con los filtros elegidos." />;
  }
  const todas = seleccion.size === recomendaciones.length;
  function toggle(id: number) {
    const next = new Set(seleccion);
    if (next.has(id)) next.delete(id);
    else next.add(id);
    onSeleccion(next);
  }
  return (
    <div className="table-scroll">
      <table className="data-table ia-reco-table">
        <thead>
          <tr>
            <th className="check-cell">
              <input
                type="checkbox"
                aria-label="Seleccionar todas"
                checked={todas}
                onChange={() => onSeleccion(todas ? new Set() : new Set(recomendaciones.map((r) => r.inventarioId)))}
              />
            </th>
            <th>Prioridad</th><th>Producto</th><th>Sucursal</th><th>Proveedor</th>
            <th className="num">Stock / mín.</th><th>Tendencia</th><th className="num">Puntaje</th><th className="num">Cantidad</th>
          </tr>
        </thead>
        <tbody>
          {recomendaciones.map((rec) => (
            <FilaRecomendacion
              key={rec.inventarioId}
              rec={rec}
              elegida={seleccion.has(rec.inventarioId)}
              cantidad={cantidades[rec.inventarioId] ?? ""}
              valida={cantidadValida(cantidades, rec)}
              onToggle={() => toggle(rec.inventarioId)}
              onCantidad={(valor) => onCantidades((c) => ({ ...c, [rec.inventarioId]: valor }))}
            />
          ))}
        </tbody>
      </table>
    </div>
  );
}

function BajaRotacionCard({ productos }: Readonly<{ productos: AnalisisInventarioResponse["productosBajaRotacion"] }>) {
  return (
    <Card className="ia-section">
      <h3 className="section-title">Productos de baja rotación</h3>
      {productos.length === 0 ? (
        <p className="muted">No hay productos de baja rotación con los filtros elegidos.</p>
      ) : (
        <table className="data-table compact">
          <thead><tr><th>Producto</th><th className="num">Stock</th><th className="num">Vendidas 30 días</th></tr></thead>
          <tbody>
            {productos.map((p) => (
              <tr key={p.productoId}><td><strong>{p.nombre}</strong> <code>{p.codigo}</code></td><td className="num">{number(p.stock)}</td><td className="num">{number(p.unidadesVendidas)}</td></tr>
            ))}
          </tbody>
        </table>
      )}
    </Card>
  );
}

function MensajeBorradores({ grupos, productos }: Readonly<{ grupos: number; productos: number }>) {
  const ordenes = grupos === 1 ? "creará 1 orden de compra" : `crearán ${grupos} órdenes de compra`;
  return (
    <p>
      Se {ordenes} (una por proveedor y sucursal) con {plural(productos, "producto", "productos")}, en estado <b>Pendiente</b> y con origen <b>Agente</b>.
      Ninguna se envía al proveedor hasta que el comprador o el gerente la apruebe.
    </p>
  );
}

function ResumenInventario({ result }: Readonly<{ result: AnalisisInventarioResponse }>) {
  const recomendaciones = result.recomendaciones;
  const alta = recomendaciones.filter((r) => r.prioridad === "ALTA").length;
  const agotados = recomendaciones.filter((r) => r.stockActual <= 0).length;
  return (
    <div className="stats-grid ia-stats">
      <StatCard label="Recomendaciones" value={number(recomendaciones.length)} detail="Productos bajo el mínimo" />
      <StatCard label="Prioridad alta" value={number(alta)} tone="red" />
      <StatCard label="Agotados" value={number(agotados)} tone="amber" />
      <StatCard label="Baja rotación" value={number(result.productosBajaRotacion.length)} detail="Con stock y pocas ventas en 30 días" tone="green" />
    </div>
  );
}

function ResumenSeleccion({ elegidas, grupos }: Readonly<{ elegidas: number; grupos: number }>) {
  if (elegidas === 0) return null;
  return <small className="muted">{elegidas} seleccionadas · {plural(grupos, "orden", "órdenes")}</small>;
}

function AgenteInventarioPanel() {
  const toast = useToast();
  const [sucursal, setSucursal] = useState<number | null>(null);
  const [categoria, setCategoria] = useState<number | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [result, setResult] = useState<AnalisisInventarioResponse | null>(null);
  const [seleccion, setSeleccion] = useState<Set<number>>(new Set());
  const [cantidades, setCantidades] = useState<Record<number, string>>({});
  const [confirmando, setConfirmando] = useState(false);
  const [creando, setCreando] = useState(false);
  const [creadas, setCreadas] = useState<OrdenCompraResponse[]>([]);

  async function run() {
    setLoading(true);
    setError(null);
    setCreadas([]);
    try {
      const r = await iaApi.agenteInventario({ sucursalId: sucursal, categoriaId: categoria });
      setResult(r);
      setSeleccion(new Set());
      setCantidades(Object.fromEntries(r.recomendaciones.map((rec) => [rec.inventarioId, String(rec.cantidadSugerida)])));
    } catch (err) {
      setResult(null);
      setError(iaError(err));
    } finally {
      setLoading(false);
    }
  }

  const recomendaciones = result?.recomendaciones ?? [];
  const elegidas = recomendaciones.filter((rec) => seleccion.has(rec.inventarioId));
  const invalidas = elegidas.some((rec) => !cantidadValida(cantidades, rec));
  const grupos = new Set(elegidas.map((rec) => `${rec.proveedorId}-${rec.sucursalId}`)).size;

  async function crearBorradores() {
    setCreando(true);
    try {
      const ordenes = await iaApi.crearBorradores(
        elegidas.map((rec) => ({ productoId: rec.productoId, sucursalId: rec.sucursalId, cantidad: Number(cantidades[rec.inventarioId]) })),
      );
      setCreadas(ordenes);
      setSeleccion(new Set());
      setConfirmando(false);
      toast.success(`Se ${ordenes.length === 1 ? "creó" : "crearon"} ${plural(ordenes.length, "orden", "órdenes")} en estado Pendiente. Deben aprobarse antes de enviarse al proveedor.`);
    } catch (err) {
      toast.error(err);
    } finally {
      setCreando(false);
    }
  }

  return (
    <div className="ia-panel">
      <Card className="list-card">
        <div className="list-toolbar">
          <SucursalSelect value={sucursal} onChange={setSucursal} />
          <CategoriaSelect value={categoria} onChange={setCategoria} />
          <div className="toolbar-actions">
            <Button onClick={run} loading={loading}><Sparkles size={16} /> {result ? "Volver a analizar" : "Ejecutar análisis"}</Button>
          </div>
        </div>
        <EstadoAgente inactivo={!result && !loading} error={error} titulo="Agente analista de inventario" texto="Detecta productos bajo el mínimo y de baja rotación, propone cantidades de reposición y explica sus criterios. Antes de priorizar consulta la tendencia de ventas al agente comercial." />
      </Card>

      {result && (
        <>
          <ResumenInventario result={result} />

          {result.interaccion && <InteraccionAgentes interaccion={result.interaccion} />}

          <AnalisisCard analisis={result.analisis} titulo="Análisis del agente de inventario" />

          {creadas.length > 0 && <OrdenesCreadas ordenes={creadas} />}

          <Card className="list-card">
            <div className="list-toolbar ia-table-head">
              <h3 className="section-title">Recomendaciones de reposición</h3>
              <div className="toolbar-actions">
                <ResumenSeleccion elegidas={elegidas.length} grupos={grupos} />
                <Button onClick={() => setConfirmando(true)} disabled={!elegidas.length || invalidas}>
                  <ClipboardList size={16} /> Crear borradores de orden
                </Button>
              </div>
            </div>
            {invalidas && <p className="field-error toolbar-error">Las cantidades deben ser enteros entre 1 y 10.000.</p>}
            <TablaRecomendaciones
              recomendaciones={recomendaciones}
              seleccion={seleccion}
              onSeleccion={setSeleccion}
              cantidades={cantidades}
              onCantidades={setCantidades}
            />
          </Card>

          <div className="dashboard-grid ia-grid">
            <BajaRotacionCard productos={result.productosBajaRotacion} />
            <Criterios criterios={result.criterios} />
          </div>
        </>
      )}

      <ConfirmDialog
        open={confirmando}
        title="Crear borradores de orden"
        confirmLabel="Crear borradores"
        loading={creando}
        onClose={() => setConfirmando(false)}
        onConfirm={crearBorradores}
        message={<MensajeBorradores grupos={grupos} productos={elegidas.length} />}
      />
    </div>
  );
}

// ---------- Agente comercial (RF-15) ----------

function TablaTendencias({ titulo, productos, vacio }: Readonly<{ titulo: string; productos: TendenciaProducto[]; vacio: string }>) {
  return (
    <Card className="ia-section">
      <h3 className="section-title">{titulo}</h3>
      {productos.length === 0 ? (
        <p className="muted">{vacio}</p>
      ) : (
        <table className="data-table compact">
          <thead><tr><th>Producto</th><th className="num">Unidades</th><th className="num">Anterior</th><th>Tendencia</th></tr></thead>
          <tbody>
            {productos.map((p) => (
              <tr key={p.productoId}>
                <td><strong>{p.producto}</strong> <code>{p.codigo}</code></td>
                <td className="num">{number(p.unidades)}</td>
                <td className="num">{number(p.unidadesAnterior)}</td>
                <td><TendenciaBadge tendencia={p.tendencia} variacion={p.variacionPorcentaje} /></td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </Card>
  );
}

function participacion(valor: number, total: number) {
  return total ? percent((valor / total) * 100) : "—";
}

function ResultadoComercial({ result }: Readonly<{ result: AnalisisComercialResponse }>) {
  const totalCategorias = result.ventasPorCategoria.reduce((sum, c) => sum + c.valor, 0);
  return (
    <>
      <p className="ia-interaction">
        <ArrowLeftRight size={15} />
        <span>
          Del {shortDate(result.fechaInicio)} al {shortDate(result.fechaFin)}, comparado con {shortDate(result.fechaInicioAnterior)} – {shortDate(result.fechaFinAnterior)}.
        </span>
      </p>
      <div className="stats-grid ia-stats ia-stats-5">
        <StatCard label="Ventas" value={money(result.resumen.ventas)} detail={<TrendPill value={result.resumen.crecimientoPorcentaje} />} />
        <StatCard label="Periodo anterior" value={money(result.resumen.ventasAnterior)} />
        <StatCard label="N.º de ventas" value={number(result.resumen.numeroVentas)} tone="green" />
        <StatCard label="Ticket promedio" value={money(result.resumen.ticketPromedio)} tone="green" />
        <StatCard label="Margen bruto" value={percent(result.resumen.margenBrutoPorcentaje)} tone="amber" />
      </div>

      <AnalisisCard analisis={result.analisis} titulo="Análisis del agente comercial" />

      <div className="dashboard-grid ia-grid">
        <Card className="ia-section">
          <h3 className="section-title">Ventas por sucursal</h3>
          <table className="data-table compact">
            <thead><tr><th>Sucursal</th><th className="num">Ventas</th><th className="num">Anterior</th><th className="num">Variación</th></tr></thead>
            <tbody>
              {result.ventasPorSucursal.map((s) => (
                <tr key={s.sucursalId}><td>{s.sucursal}</td><td className="amount">{money(s.ventas)}</td><td className="num">{money(s.ventasAnterior)}</td><td className="num"><TrendPill value={s.variacionPorcentaje} /></td></tr>
              ))}
            </tbody>
          </table>
        </Card>
        <Card className="ia-section">
          <h3 className="section-title">Ventas por categoría</h3>
          <table className="data-table compact">
            <thead><tr><th>Categoría</th><th className="num">Ventas</th><th className="num">Participación</th></tr></thead>
            <tbody>
              {result.ventasPorCategoria.map((c) => (
                <tr key={c.etiqueta}><td>{c.etiqueta}</td><td className="amount">{money(c.valor)}</td><td className="num">{participacion(c.valor, totalCategorias)}</td></tr>
              ))}
            </tbody>
          </table>
        </Card>
      </div>

      <div className="dashboard-grid ia-grid">
        <TablaTendencias titulo="Productos en alza" productos={result.productosEnAlza} vacio="Ningún producto creció por encima del umbral." />
        <TablaTendencias titulo="Productos en baja" productos={result.productosEnBaja} vacio="Ningún producto cayó por debajo del umbral." />
      </div>

      <Criterios criterios={result.criterios} />
    </>
  );
}

function AgenteComercialPanel() {
  const hoy = toIsoDate(new Date());
  const [desde, setDesde] = useState(toIsoDate(addDays(new Date(), -29)));
  const [hasta, setHasta] = useState(hoy);
  const [sucursal, setSucursal] = useState<number | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [result, setResult] = useState<AnalisisComercialResponse | null>(null);
  const rangoValido = !!desde && !!hasta && desde <= hasta;

  async function run() {
    if (!rangoValido) return;
    setLoading(true);
    setError(null);
    try {
      setResult(await iaApi.agenteComercial({ fechaInicio: desde, fechaFin: hasta, sucursalId: sucursal }));
    } catch (err) {
      setResult(null);
      setError(iaError(err));
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="ia-panel">
      <Card className="list-card">
        <div className="list-toolbar">
          <label className="inline-field"><span>Desde</span><input type="date" value={desde} max={hasta} onChange={(e) => setDesde(e.target.value)} /></label>
          <label className="inline-field"><span>Hasta</span><input type="date" value={hasta} min={desde} max={hoy} onChange={(e) => setHasta(e.target.value)} /></label>
          <SucursalSelect value={sucursal} onChange={setSucursal} />
          <div className="toolbar-actions">
            <Button onClick={run} loading={loading} disabled={!rangoValido}><Sparkles size={16} /> {result ? "Volver a analizar" : "Ejecutar análisis"}</Button>
          </div>
        </div>
        {!rangoValido && <p className="field-error toolbar-error">La fecha inicial no puede ser posterior a la final.</p>}
        <EstadoAgente inactivo={!result && !loading} error={error} titulo="Agente analista comercial" texto="Analiza las ventas por producto, sucursal y periodo frente al periodo anterior de igual duración, identifica tendencias y sugiere acciones." />
      </Card>

      {result && <ResultadoComercial result={result} />}
    </div>
  );
}
