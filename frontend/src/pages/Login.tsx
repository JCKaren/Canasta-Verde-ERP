import { Eye, EyeOff, LockKeyhole, Mail } from "lucide-react";
import { useState, type FormEvent } from "react";
import { useLocation, useNavigate } from "react-router-dom";
import { ApiError } from "../api/client";
import { Brand } from "../components/Layout";
import { Button, FormError, FormField } from "../components/ui";
import { useAuth } from "../context/AuthContext";
import { can, homeFor } from "../utils/permissions";
import { MAIN_MENU, ADMIN_MENU } from "../components/navigation";
import type { Rol } from "../types";
import { type Errors, mensajeDeError, errorCorreo } from "../utils/validation";

function validarLogin(email: string, password: string): Errors {
  const next: Errors = {};
  const correo = errorCorreo(email);
  if (correo) next.email = correo;
  if (!password) next.password = "La contraseña es obligatoria";
  return next;
}

function rutaDeRegreso(from: string | undefined, rol: Rol) {
  if (!from) return homeFor(rol);
  const permitida = [...MAIN_MENU, ...ADMIN_MENU].some((item) => from.startsWith(item.to) && can(rol, item.permiso));
  return permitida ? from : homeFor(rol);
}

export default function Login() {
  const [showPassword, setShowPassword] = useState(false);
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [errors, setErrors] = useState<Errors>({});
  const [formError, setFormError] = useState<string | null>(() => {
    const message = sessionStorage.getItem("cv_auth_message");
    sessionStorage.removeItem("cv_auth_message");
    return message;
  });
  const [loading, setLoading] = useState(false);
  const { login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();

  async function submit(event: FormEvent) {
    event.preventDefault();
    const next = validarLogin(email, password);
    setErrors(next);
    setFormError(null);
    if (Object.keys(next).length) return;

    setLoading(true);
    try {
      const usuario = await login(email.trim(), password);
      const from = (location.state as { from?: string } | null)?.from;
      navigate(rutaDeRegreso(from, usuario.rol), { replace: true });
    } catch (error) {
      if (error instanceof ApiError && error.errores.length) setErrors(error.fieldErrors());
      setFormError(mensajeDeError(error, "No fue posible iniciar sesión"));
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="login-page">
      <section className="login-visual">
        <Brand large />
        <div className="login-copy">
          <span className="login-kicker">GESTIÓN SIMPLE. DECISIONES CLARAS.</span>
          <h1>Ventas, inventario y abastecimiento en un solo lugar</h1>
          <p>Cada venta actualiza el inventario de su sucursal y cada faltante genera una alerta de reposición.</p>
        </div>
        <figure className="login-photo">
          <img src="/login-publi.webp" alt="Góndola de frutas y verduras frescas" />
        </figure>
        <div className="location-pills">
          <span>Laureles</span>
          <span>Envigado</span>
          <span>Itagüí</span>
          <span>Bello</span>
        </div>
      </section>
      <section className="login-form-wrap">
        <form className="login-form" onSubmit={submit} noValidate>
          <div className="mobile-brand">
            <Brand />
          </div>
          <p className="eyebrow">CANASTA VERDE ERP</p>
          <h2>Iniciar sesión</h2>
          <p className="login-intro">Ingrese con su correo corporativo para acceder al sistema.</p>
          <FormField label="Correo electrónico" error={errors.email}>
            <div className="input-with-icon">
              <Mail size={18} />
              <input
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="nombre@canastaverde.test"
                autoComplete="username"
                type="email"
                maxLength={120}
              />
            </div>
          </FormField>
          <FormField label="Contraseña" error={errors.password}>
            <div className="input-with-icon">
              <LockKeyhole size={18} />
              <input
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                type={showPassword ? "text" : "password"}
                placeholder="Ingrese su contraseña"
                autoComplete="current-password"
                maxLength={72}
              />
              <button
                type="button"
                onClick={() => setShowPassword(!showPassword)}
                aria-label={showPassword ? "Ocultar contraseña" : "Mostrar contraseña"}
              >
                {showPassword ? <EyeOff size={18} /> : <Eye size={18} />}
              </button>
            </div>
          </FormField>
          <FormError message={formError} />
          <Button type="submit" loading={loading} className="login-button">
            {loading ? "Ingresando…" : "Iniciar sesión"}
          </Button>
          <small className="login-footer">© 2026 Canasta Verde · Medellín, Colombia</small>
        </form>
      </section>
    </div>
  );
}
