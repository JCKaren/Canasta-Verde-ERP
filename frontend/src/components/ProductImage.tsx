import { ImagePlus, Link2, Package, Trash2 } from "lucide-react";
import { useRef, useState, type ChangeEvent } from "react";
import { mensajeDeError } from "../utils/validation";

const TIPOS = ["image/png", "image/jpeg", "image/webp"];
const MAX_ARCHIVO = 8 * 1024 * 1024; // archivo original: 8 MB
const LADO_MAXIMO = 640; // px; la imagen se guarda redimensionada

/**
 * Redimensiona la imagen en el navegador y la devuelve como data URL JPEG.
 * Así se guarda liviana (normalmente 40–90 KB) sin necesitar un servicio de archivos.
 */
function textoBotonImagen(procesando: boolean, value: string) {
  if (procesando) return "Procesando…";
  return value ? "Cambiar imagen" : "Subir imagen";
}

export function redimensionarImagen(file: File): Promise<string> {
  return new Promise((resolve, reject) => {
    if (!TIPOS.includes(file.type)) return reject(new Error("Use una imagen PNG, JPG o WEBP"));
    if (file.size > MAX_ARCHIVO) return reject(new Error("La imagen supera 8 MB"));
    const url = URL.createObjectURL(file);
    const img = new Image();
    img.onload = () => {
      const escala = Math.min(1, LADO_MAXIMO / Math.max(img.width, img.height));
      const canvas = document.createElement("canvas");
      canvas.width = Math.round(img.width * escala);
      canvas.height = Math.round(img.height * escala);
      const ctx = canvas.getContext("2d");
      if (!ctx) return reject(new Error("No fue posible procesar la imagen"));
      ctx.fillStyle = "#ffffff";
      ctx.fillRect(0, 0, canvas.width, canvas.height);
      ctx.drawImage(img, 0, 0, canvas.width, canvas.height);
      URL.revokeObjectURL(url);
      resolve(canvas.toDataURL("image/jpeg", 0.82));
    };
    img.onerror = () => {
      URL.revokeObjectURL(url);
      reject(new Error("El archivo no es una imagen válida"));
    };
    img.src = url;
  });
}

/** Imagen del producto o, si no tiene, un ícono de reemplazo. Se ajusta al contenedor. */
export function ProductThumb({ src, alt, size = 30 }: Readonly<{ src?: string | null; alt: string; size?: number }>) {
  const [error, setError] = useState(false);
  if (!src || error) return <Package size={size} strokeWidth={1.5} aria-hidden="true" />;
  return <img src={src} alt={alt} loading="lazy" onError={() => setError(true)} />;
}

/** Campo de formulario para la imagen: subir archivo, pegar URL o quitarla. */
export function ProductImageField({ value, onChange, error }: Readonly<{ value: string; onChange: (value: string) => void; error?: string }>) {
  const inputRef = useRef<HTMLInputElement>(null);
  const [modoUrl, setModoUrl] = useState(false);
  const [procesando, setProcesando] = useState(false);
  const [localError, setLocalError] = useState<string | null>(null);

  async function elegir(event: ChangeEvent<HTMLInputElement>) {
    const file = event.target.files?.[0];
    event.target.value = "";
    if (!file) return;
    setProcesando(true);
    setLocalError(null);
    try {
      onChange(await redimensionarImagen(file));
      setModoUrl(false);
    } catch (err) {
      setLocalError(mensajeDeError(err, "No fue posible cargar la imagen"));
    } finally {
      setProcesando(false);
    }
  }

  const mensaje = localError ?? error;
  return (
    <div className={`image-field ${mensaje ? "has-error" : ""}`}>
      <span className="image-field-label">Imagen del producto</span>
      <div className="image-field-body">
        <div className="image-field-preview">
          <ProductThumb src={value} alt="Vista previa" size={28} />
        </div>
        <div className="image-field-actions">
          <div className="image-field-buttons">
            <button type="button" className="details-button" onClick={() => inputRef.current?.click()} disabled={procesando}>
              <ImagePlus size={14} /> {textoBotonImagen(procesando, value)}
            </button>
            <button type="button" className="details-button" onClick={() => setModoUrl((v) => !v)}>
              <Link2 size={14} /> Usar URL
            </button>
            {value && (
              <button type="button" className="details-button" onClick={() => onChange("")}>
                <Trash2 size={14} /> Quitar
              </button>
            )}
          </div>
          {modoUrl && (
            <input
              value={value.startsWith("data:") ? "" : value}
              onChange={(e) => onChange(e.target.value.trim())}
              placeholder="https://… o /productos/archivo.jpg"
              aria-label="URL de la imagen"
            />
          )}
          <small className={mensaje ? "field-error" : "field-hint"}>{mensaje ?? "PNG, JPG o WEBP. Se ajusta al tamaño de la tarjeta del punto de venta."}</small>
        </div>
      </div>
      <input ref={inputRef} type="file" accept={TIPOS.join(",")} hidden onChange={elegir} />
    </div>
  );
}
