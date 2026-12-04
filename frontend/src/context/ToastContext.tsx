import { CheckCircle2, CircleAlert, X } from "lucide-react";
import { createContext, useCallback, useContext, useMemo, useState, type ReactNode } from "react";
import { errorMessage } from "../api/client";

type Toast = { id: number; type: "success" | "error"; text: string };

type ToastValue = {
  success: (text: string) => void;
  error: (errorOrText: unknown) => void;
};

const ToastContext = createContext<ToastValue | null>(null);

export function ToastProvider({ children }: Readonly<{ children: ReactNode }>) {
  const [toasts, setToasts] = useState<Toast[]>([]);

  const remove = useCallback((id: number) => setToasts((list) => list.filter((toast) => toast.id !== id)), []);

  const push = useCallback(
    (type: Toast["type"], text: string) => {
      const id = Date.now() + Math.random();
      setToasts((list) => [...list, { id, type, text }]);
      window.setTimeout(() => remove(id), type === "error" ? 6000 : 3500);
    },
    [remove],
  );

  const value = useMemo<ToastValue>(
    () => ({
      success: (text) => push("success", text),
      error: (errorOrText) => push("error", typeof errorOrText === "string" ? errorOrText : errorMessage(errorOrText)),
    }),
    [push],
  );

  return (
    <ToastContext.Provider value={value}>
      {children}
      <div className="toast-stack" role="status" aria-live="polite">
        {toasts.map((toast) => (
          <div key={toast.id} className={`toast toast-${toast.type}`}>
            {toast.type === "success" ? <CheckCircle2 size={18} /> : <CircleAlert size={18} />}
            <span>{toast.text}</span>
            <button onClick={() => remove(toast.id)} aria-label="Cerrar">
              <X size={16} />
            </button>
          </div>
        ))}
      </div>
    </ToastContext.Provider>
  );
}

export function useToast() {
  const value = useContext(ToastContext);
  if (!value) throw new Error("useToast debe usarse dentro de ToastProvider");
  return value;
}
