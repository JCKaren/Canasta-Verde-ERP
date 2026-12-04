import { Bot, Boxes, CircleAlert, ClipboardList, Send, Sparkles, TrendingUp } from "lucide-react";
import { useRef, useState, useEffect, type FormEvent, type ReactNode } from "react";
import { ApiError } from "../api/client";
import { IA_NO_DISPONIBLE, iaApi, type ResultadoAgente, type TipoAgente } from "../api/ia";
import { AiLabel, Button, Card, PageHeader } from "../components/ui";
import { useAuth } from "../context/AuthContext";
import { initials } from "../utils/format";

type Mensaje = { from: "user" | "bot"; text: string; error?: boolean };

const SUGERENCIAS = [
  "¿Cuáles fueron las ventas de este mes?",
  "¿Qué productos están bajo el mínimo?",
  "¿Qué proveedor entrega con más retraso?",
];

/** Mensaje comprensible y sin trazas cuando la IA falla (RNF-08). */
function iaError(error: unknown) {
  if (error instanceof ApiError && error.status !== 0 && error.status !== 404 && error.status < 500) return error.message;
  return IA_NO_DISPONIBLE;
}

export default function Assistant() {
  const { user, can } = useAuth();
  // El gerente usa el chatbot y ambos agentes; el comprador solo el agente de inventario.
  const completo = can("asistenteIa");
  const [messages, setMessages] = useState<Mensaje[]>([
    { from: "bot", text: `Puedo responder preguntas sobre ventas, inventario, proveedores y KPI usando los datos del ERP. Si no tengo datos para responder, se lo diré.` },
  ]);
  const [text, setText] = useState("");
  const [sending, setSending] = useState(false);
  const endRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    endRef.current?.scrollIntoView({ behavior: "smooth" });
  }, [messages]);

  async function send(value = text) {
    const pregunta = value.trim();
    if (!pregunta || sending) return;
    setMessages((m) => [...m, { from: "user", text: pregunta }]);
    setText("");
    setSending(true);
    try {
      const { respuesta } = await iaApi.chat(pregunta);
      setMessages((m) => [...m, { from: "bot", text: respuesta }]);
    } catch (error) {
      setMessages((m) => [...m, { from: "bot", text: iaError(error), error: true }]);
    } finally {
      setSending(false);
    }
  }

  if (!completo) {
    return (
      <div>
        <PageHeader eyebrow="INTELIGENCIA DE NEGOCIO" title="Asistente IA" description="Agente analista de inventario." />
        <div className="agents-column agents-only">
          <AgentCard tipo="inventario" icon={<Boxes />} title="Agente de inventario" description="Detecta productos bajo el mínimo y de baja rotación, propone cantidades de reposición y explica sus criterios. Usa la tendencia del agente comercial para priorizar." />
          <div className="ai-notice">
            <Sparkles size={18} />
            <div><strong>Decisiones bajo su control</strong><p>Las recomendaciones se convierten en borradores de orden de compra que un humano debe aprobar.</p></div>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div>
      <PageHeader eyebrow="INTELIGENCIA DE NEGOCIO" title="Asistente IA" description="Chatbot y agentes analistas de inventario y comercial." />
      <div className="ai-layout">
        <Card className="chat-card">
          <div className="chat-head">
            <span><Bot size={20} /></span>
            <div><h2>Asistente de Canasta Verde</h2><small>Responde con funciones del sistema</small></div>
            <AiLabel />
          </div>
          <div className="chat-messages">
            {messages.map((m, i) => (
              <div key={i} className={`chat-message ${m.from} ${m.error ? "is-error" : ""}`}>
                <span>{m.from === "bot" ? <Bot size={16} /> : initials(user?.nombre)}</span>
                <div>
                  <p>{m.error && <CircleAlert size={14} />} {m.text}</p>
                  {m.from === "bot" && i > 0 && !m.error && <AiLabel />}
                </div>
              </div>
            ))}
            {sending && <div className="chat-message bot"><span><Bot size={16} /></span><div><p className="typing">Analizando…</p></div></div>}
            <div ref={endRef} />
          </div>
          <div className="quick-prompts">
            {SUGERENCIAS.map((s) => <button key={s} onClick={() => send(s)} disabled={sending}>{s}</button>)}
          </div>
          <form className="chat-input" onSubmit={(e: FormEvent) => { e.preventDefault(); send(); }}>
            <input value={text} maxLength={500} onChange={(e) => setText(e.target.value)} placeholder="Escriba una pregunta sobre la operación…" />
            <button type="submit" disabled={!text.trim() || sending} aria-label="Enviar"><Send size={18} /></button>
          </form>
        </Card>
        <div className="agents-column">
          <AgentCard tipo="inventario" icon={<Boxes />} title="Agente de inventario" description="Detecta productos bajo el mínimo y de baja rotación, propone cantidades de reposición y explica sus criterios. Usa la tendencia del agente comercial para priorizar." />
          <AgentCard tipo="comercial" icon={<TrendingUp />} title="Agente comercial" description="Analiza ventas por producto, sucursal y periodo, identifica tendencias y sugiere acciones." />
          <div className="ai-notice">
            <Sparkles size={18} />
            <div><strong>Decisiones bajo su control</strong><p>Las recomendaciones se convierten en borradores de orden de compra que un humano debe aprobar.</p></div>
          </div>
        </div>
      </div>
    </div>
  );
}

function AgentCard({ tipo, icon, title, description }: { tipo: TipoAgente; icon: ReactNode; title: string; description: string }) {
  const [loading, setLoading] = useState(false);
  const [result, setResult] = useState<ResultadoAgente | null>(null);
  const [error, setError] = useState<string | null>(null);

  async function run() {
    setLoading(true);
    setError(null);
    try {
      setResult(await iaApi.ejecutarAgente(tipo));
    } catch (err) {
      setResult(null);
      setError(iaError(err));
    } finally {
      setLoading(false);
    }
  }

  return (
    <Card className="agent-card">
      <span className="agent-icon">{icon}</span>
      <div>
        <h3>{title}</h3>
        <p>{description}</p>
      </div>
      <Button variant="secondary" onClick={run} loading={loading}>Ejecutar análisis</Button>
      {error && <p className="agent-error"><CircleAlert size={15} /> {error}</p>}
      {result && (
        <div className="agent-result">
          <AiLabel />
          <p><b>{result.resumen}</b></p>
          {result.hallazgos.length > 0 && <ul>{result.hallazgos.map((h, i) => <li key={i}>{h}</li>)}</ul>}
          {result.recomendaciones.map((r, i) => (
            <div key={i} className="agent-recommendation">
              <p>{r.producto && <b>{r.producto}{r.sucursal ? ` · ${r.sucursal}` : ""}: </b>}{r.justificacion}</p>
              {tipo === "inventario" && r.cantidadSugerida && (
                <Button size="sm" variant="outline" disabled title="Disponible cuando el backend exponga el endpoint del agente">
                  <ClipboardList size={14} /> Crear borrador de orden ({r.cantidadSugerida} und.)
                </Button>
              )}
            </div>
          ))}
          {result.criterios.length > 0 && <small>Criterios: {result.criterios.join(" · ")}</small>}
        </div>
      )}
    </Card>
  );
}
