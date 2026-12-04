// Validaciones del frontend iguales a las del backend (application/dto/request).
// RNF-02: una cantidad negativa o un precio vacío se rechaza con un mensaje.

export type Errors = Record<string, string>;

export const isEmail = (value: string) => {
  if (/\s/.test(value)) return false;
  const partes = value.split("@");
  if (partes.length !== 2) return false;
  const [usuario, dominio] = partes;
  const punto = dominio.lastIndexOf(".");
  return usuario.length > 0 && punto > 0 && punto < dominio.length - 1;
};
export const isPhone = (value: string) => /^\+?\d{7,15}$/.test(value);
export const isDocumento = (value: string) => /^\d{5,20}$/.test(value);
export const isNit = (value: string) => /^\d{6,12}-\d$/.test(value);
export const isCodigoProducto = (value: string) => /^[A-Za-z0-9-]{3,30}$/.test(value);
export const isPassword = (value: string) =>
  value.length >= 8 && value.length <= 72 && /[A-Za-z]/.test(value) && /\d/.test(value);

export function isInteger(value: string | number, min: number, max: number) {
  const text = String(value).trim();
  if (!/^-?\d+$/.test(text)) return false;
  const n = Number(text);
  return n >= min && n <= max;
}

export function isMoney(value: string | number) {
  const text = String(value).trim();
  return /^\d{1,12}(\.\d{1,2})?$/.test(text) && Number(text) >= 0.01;
}

/** null si el texto está vacío (los campos opcionales viajan como null). */
export const optional = (value: string) => (value.trim() === "" ? null : value.trim());

export const hasErrors = (errors: Errors) => Object.keys(errors).length > 0;

export function mensajeDeError(error: unknown, porDefecto: string) {
  return error instanceof Error ? error.message : porDefecto;
}

export function errorCorreo(email: string) {
  if (!email.trim()) return "El correo es obligatorio";
  if (!isEmail(email.trim())) return "El correo no tiene un formato válido";
  return null;
}
