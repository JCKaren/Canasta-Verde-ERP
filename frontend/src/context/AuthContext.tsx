import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from "react";
import { authApi } from "../api/auth";
import { clearSession, getToken, UNAUTHORIZED_EVENT } from "../api/client";
import type { Rol, UsuarioResponse } from "../types";
import { can, restringidoASucursal, type Permiso } from "../utils/permissions";

type AuthValue = {
  user: UsuarioResponse | null;
  isAuthenticated: boolean;
  login: (email: string, password: string) => Promise<UsuarioResponse>;
  logout: () => void;
  can: (permiso: Permiso) => boolean;
  rol: Rol | undefined;
  /** true para ADMIN_SUCURSAL y CAJERO: siempre trabajan sobre user.sucursalId. */
  restringido: boolean;
};

const AuthContext = createContext<AuthValue | null>(null);

const ROLES: Rol[] = ["GERENTE", "ADMIN_SUCURSAL", "CAJERO", "COMPRADOR"];

function usuarioSeguro(usuario: UsuarioResponse): UsuarioResponse {
  if (!ROLES.includes(usuario.rol)) throw new Error("Rol no válido");
  return {
    id: Number(usuario.id),
    nombre: String(usuario.nombre),
    email: String(usuario.email),
    rol: usuario.rol,
    sucursalId: usuario.sucursalId == null ? null : Number(usuario.sucursalId),
    sucursal: usuario.sucursal == null ? null : String(usuario.sucursal),
    activo: Boolean(usuario.activo),
  };
}

function guardarUsuario(usuario: UsuarioResponse) {
  const seguro = usuarioSeguro(usuario);
  localStorage.setItem("cv_usuario", JSON.stringify(seguro));
  return seguro;
}

function storedUser(): UsuarioResponse | null {
  const expires = localStorage.getItem("cv_expira");
  if (!getToken() || (expires && new Date(expires) <= new Date())) {
    clearSession();
    return null;
  }
  try {
    const raw = localStorage.getItem("cv_usuario");
    return raw ? (JSON.parse(raw) as UsuarioResponse) : null;
  } catch {
    clearSession();
    return null;
  }
}

export function AuthProvider({ children }: Readonly<{ children: ReactNode }>) {
  const [user, setUser] = useState<UsuarioResponse | null>(storedUser);

  const logout = useCallback(() => {
    clearSession();
    setUser(null);
  }, []);

  const login = useCallback(async (email: string, password: string) => {
    const response = await authApi.login(email, password);
    localStorage.setItem("cv_token", response.token);
    localStorage.setItem("cv_expira", response.expiraEn);
    const usuario = guardarUsuario(response.usuario);
    setUser(usuario);
    return usuario;
  }, []);

  // Refresca el perfil al abrir la app (rol o sucursal pudieron cambiar).
  useEffect(() => {
    if (!getToken()) return;
    authApi
      .me()
      .then((perfil) => {
        setUser(guardarUsuario(perfil));
      })
      .catch(() => undefined);
  }, []);

  // El cliente HTTP emite este evento cuando el backend responde 401.
  useEffect(() => {
    const onUnauthorized = () => setUser(null);
    window.addEventListener(UNAUTHORIZED_EVENT, onUnauthorized);
    return () => window.removeEventListener(UNAUTHORIZED_EVENT, onUnauthorized);
  }, []);

  // Cierra la sesión cuando vence el JWT aunque no haya peticiones.
  useEffect(() => {
    const expires = localStorage.getItem("cv_expira");
    if (!user || !expires) return;
    const ms = new Date(expires).getTime() - Date.now();
    const timer = window.setTimeout(() => {
      sessionStorage.setItem("cv_auth_message", "Su sesión expiró, inicie sesión de nuevo");
      logout();
    }, Math.max(ms, 0));
    return () => window.clearTimeout(timer);
  }, [user, logout]);

  const value = useMemo<AuthValue>(
    () => ({
      user,
      isAuthenticated: Boolean(user),
      login,
      logout,
      rol: user?.rol,
      restringido: restringidoASucursal(user?.rol),
      can: (permiso: Permiso) => can(user?.rol, permiso),
    }),
    [user, login, logout],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const value = useContext(AuthContext);
  if (!value) throw new Error("useAuth debe usarse dentro de AuthProvider");
  return value;
}
