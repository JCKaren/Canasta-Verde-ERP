import { BellRing, LogOut, Menu, PanelLeftClose, PanelLeftOpen, Settings, X } from "lucide-react";
import { useEffect, useState } from "react";
import { NavLink, Outlet, useLocation, useNavigate } from "react-router-dom";
import { alertasApi } from "../api/alertas";
import { useAuth } from "../context/AuthContext";
import { initials } from "../utils/format";
import type { UsuarioResponse } from "../types";
import { ROL_LABEL } from "../utils/labels";
import type { Permiso } from "../utils/permissions";
import { ADMIN_MENU, MAIN_MENU } from "./navigation";

export function Brand({ large = false }: Readonly<{ large?: boolean }>) {
  return (
    <div className={`brand ${large ? "brand-large" : ""}`}>
      <span className="brand-mark" aria-hidden="true">
        <img src="/logo.svg" alt="" />
      </span>
      <span className="brand-text">Canasta Verde</span>
    </div>
  );
}

/** Cuenta de alertas ABIERTAS para el contador del menú. Se refresca cada 2 minutos. */
function useOpenAlerts(enabled: boolean, sucursalId: number | null) {
  const [count, setCount] = useState<number | null>(null);
  const location = useLocation();
  useEffect(() => {
    if (!enabled) return;
    let active = true;
    const load = () => {
      alertasApi
        .buscar({ estado: "ABIERTA", sucursalId })
        .then((list) => active && setCount(list.length))
        .catch(() => undefined);
    };
    load();
    const timer = window.setInterval(load, 120_000);
    // Las ventas y las órdenes generadas desde alertas avisan para refrescar el contador.
    window.addEventListener("cv:alertas", load);
    return () => {
      active = false;
      window.clearInterval(timer);
      window.removeEventListener("cv:alertas", load);
    };
  }, [enabled, sucursalId, location.pathname]);
  return count;
}

/** Título del módulo según la ruta (se muestra arriba a la izquierda). */
const MODULE_TITLES: [string, string][] = [
  ["/dashboard", "Dashboard"],
  ["/ventas/nueva", "Punto de venta"],
  ["/ventas", "Ventas"],
  ["/inventario", "Inventario"],
  ["/alertas", "Alertas de stock"],
  ["/ordenes", "Órdenes de compra"],
  ["/productos", "Productos"],
  ["/proveedores", "Proveedores"],
  ["/clientes", "Clientes"],
  ["/asistente", "Asistente IA"],
  ["/admin", "Administración"],
];

function moduleTitle(pathname: string) {
  return MODULE_TITLES.find(([prefix]) => pathname === prefix || pathname.startsWith(`${prefix}/`))?.[1] ?? "";
}

function clase(base: string, activo: boolean, extra: string) {
  return activo ? `${base} ${extra}` : base;
}

function SidebarToggle({ collapsed, onToggle }: Readonly<{ collapsed: boolean; onToggle: () => void }>) {
  const texto = collapsed ? "Desplegar menú" : "Plegar menú";
  const Icono = collapsed ? PanelLeftOpen : PanelLeftClose;
  return (
    <button className="sidebar-toggle" onClick={onToggle} aria-label={texto} title={texto}>
      <Icono size={18} />
    </button>
  );
}

function MenuNav({ can, pathname }: Readonly<{ can: (permiso: Permiso) => boolean; pathname: string }>) {
  const mainMenu = MAIN_MENU.filter((item) => can(item.permiso));
  const adminMenu = ADMIN_MENU.filter((item) => can(item.permiso));
  return (
    <nav aria-label="Menú principal">
      {mainMenu.map(({ label, to, icon: Icon }) => (
        <NavLink
          key={to}
          to={to}
          end={to === "/ventas"}
          className={({ isActive }) => clase("nav-item", isActive, "active")}
          title={label}
        >
          <Icon />
          <span>{label}</span>
        </NavLink>
      ))}
      {adminMenu.length > 0 && (
        <>
          <div className="nav-separator">Configuración</div>
          <NavLink to={adminMenu[0].to} className={clase("nav-item", pathname.startsWith("/admin"), "active")} title="Administración">
            <Settings />
            <span>Administración</span>
          </NavLink>
        </>
      )}
    </nav>
  );
}

function Cuenta({ user, onSignOut }: Readonly<{ user: UsuarioResponse | null; onSignOut: () => void }>) {
  return (
    <div className="sidebar-account">
      <div className="account-row">
        <span className="avatar avatar-small" title={user?.nombre}>{initials(user?.nombre)}</span>
        <div>
          <strong>{user?.nombre}</strong>
          <small>{user ? ROL_LABEL[user.rol] : ""}</small>
        </div>
      </div>
      <button onClick={onSignOut} title="Cerrar sesión">
        <LogOut size={17} /> <span>Cerrar sesión</span>
      </button>
    </div>
  );
}

function BotonAlertas({ alerts, activo, onClick }: Readonly<{ alerts: number | null; activo: boolean; onClick: () => void }>) {
  const etiqueta = alerts ? `${alerts} alertas de stock abiertas` : "Alertas de stock";
  const titulo = alerts ? etiqueta : "Alertas de stock: sin alertas abiertas";
  return (
    <button className={clase("notification", activo, "active")} onClick={onClick} aria-label={etiqueta} title={titulo}>
      <BellRing size={18} />
      {alerts ? <b>{alerts > 99 ? "99+" : alerts}</b> : null}
    </button>
  );
}

export default function Layout() {
  const { user, logout, can, restringido } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [mobileOpen, setMobileOpen] = useState(false);
  const [collapsed, setCollapsed] = useState(() => localStorage.getItem("cv_sidebar") === "plegado");
  useEffect(() => localStorage.setItem("cv_sidebar", collapsed ? "plegado" : "desplegado"), [collapsed]);

  const verAlertas = can("abastecimiento");
  const alerts = useOpenAlerts(verAlertas, restringido ? (user?.sucursalId ?? null) : null);

  useEffect(() => setMobileOpen(false), [location.pathname]);

  function signOut() {
    logout();
    navigate("/login", { replace: true });
  }

  return (
    <div className={clase("app-shell", collapsed, "is-collapsed")}>
      <button className="mobile-menu" onClick={() => setMobileOpen(true)} aria-label="Abrir menú">
        <Menu />
      </button>
      {mobileOpen && <button type="button" className="sidebar-overlay" onClick={() => setMobileOpen(false)} aria-label="Cerrar menú" tabIndex={-1} />}
      <aside className={clase("sidebar", mobileOpen, "sidebar-open")}>
        <div className="sidebar-top">
          <Brand />
          <button className="sidebar-close" onClick={() => setMobileOpen(false)} aria-label="Cerrar menú">
            <X />
          </button>
          <SidebarToggle collapsed={collapsed} onToggle={() => setCollapsed((value) => !value)} />
        </div>
        <MenuNav can={can} pathname={location.pathname} />
        <Cuenta user={user} onSignOut={signOut} />
      </aside>
      <main className="main">
        <header className="topbar">
          <h1 className="module-title">{moduleTitle(location.pathname)}</h1>
          <div id="topbar-slot" className="topbar-slot" />
          <div className="top-actions">
            {verAlertas && <BotonAlertas alerts={alerts} activo={location.pathname.startsWith("/alertas")} onClick={() => navigate("/alertas")} />}
            <span className="avatar" title={user?.nombre}>
              {initials(user?.nombre)}
            </span>
          </div>
        </header>
        <div className="content">
          <Outlet />
        </div>
      </main>
    </div>
  );
}
