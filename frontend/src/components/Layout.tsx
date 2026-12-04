import { BellRing, LogOut, Menu, PanelLeftClose, PanelLeftOpen, Settings, X } from "lucide-react";
import { useEffect, useState } from "react";
import { NavLink, Outlet, useLocation, useNavigate } from "react-router-dom";
import { alertasApi } from "../api/alertas";
import { useAuth } from "../context/AuthContext";
import { initials } from "../utils/format";
import { ROL_LABEL } from "../utils/labels";
import { ADMIN_MENU, MAIN_MENU } from "./navigation";

export function Brand({ large = false }: { large?: boolean }) {
  return (
    <div className={`brand ${large ? "brand-large" : ""}`}>
      <span className="brand-mark" aria-hidden="true">
        <svg viewBox="0 0 24 24" fill="none">
          <path d="M4 10h16l-1.6 9.2a2 2 0 0 1-2 1.8H7.6a2 2 0 0 1-2-1.8L4 10Z" fill="currentColor" />
          <path d="M8 10 11 4M16 10l-3-6" stroke="currentColor" strokeWidth="2" strokeLinecap="round" />
        </svg>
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
    const load = () =>
      alertasApi
        .buscar({ estado: "ABIERTA", sucursalId })
        .then((list) => active && setCount(list.length))
        .catch(() => undefined);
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

export default function Layout() {
  const { user, logout, can, restringido } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [mobileOpen, setMobileOpen] = useState(false);
  // Sidebar plegable: la preferencia se recuerda en este navegador.
  const [collapsed, setCollapsed] = useState(() => localStorage.getItem("cv_sidebar") === "plegado");
  useEffect(() => localStorage.setItem("cv_sidebar", collapsed ? "plegado" : "desplegado"), [collapsed]);

  const mainMenu = MAIN_MENU.filter((item) => can(item.permiso));
  const adminMenu = ADMIN_MENU.filter((item) => can(item.permiso));
  const alerts = useOpenAlerts(can("abastecimiento"), restringido ? (user?.sucursalId ?? null) : null);

  useEffect(() => setMobileOpen(false), [location.pathname]);

  function signOut() {
    logout();
    navigate("/login", { replace: true });
  }

  return (
    <div className={`app-shell ${collapsed ? "is-collapsed" : ""}`}>
      <button className="mobile-menu" onClick={() => setMobileOpen(true)} aria-label="Abrir menú">
        <Menu />
      </button>
      {mobileOpen && <div className="sidebar-overlay" onClick={() => setMobileOpen(false)} />}
      <aside className={`sidebar ${mobileOpen ? "sidebar-open" : ""}`}>
        <div className="sidebar-top">
          <Brand />
          <button className="sidebar-close" onClick={() => setMobileOpen(false)} aria-label="Cerrar menú">
            <X />
          </button>
          <button
            className="sidebar-toggle"
            onClick={() => setCollapsed((value) => !value)}
            aria-label={collapsed ? "Desplegar menú" : "Plegar menú"}
            title={collapsed ? "Desplegar menú" : "Plegar menú"}
          >
            {collapsed ? <PanelLeftOpen size={18} /> : <PanelLeftClose size={18} />}
          </button>
        </div>
        <nav aria-label="Menú principal">
          {mainMenu.map(({ label, to, icon: Icon }) => (
            <NavLink
              key={to}
              to={to}
              end={to === "/ventas"}
              className={({ isActive }) => (isActive ? "nav-item active" : "nav-item")}
              title={label}
            >
              <Icon />
              <span>{label}</span>
            </NavLink>
          ))}
          {adminMenu.length > 0 && (
            <>
              <div className="nav-separator">Configuración</div>
              <NavLink
                to={adminMenu[0].to}
                className={location.pathname.startsWith("/admin") ? "nav-item active" : "nav-item"}
                title="Administración"
              >
                <Settings />
                <span>Administración</span>
              </NavLink>
            </>
          )}
        </nav>
        <div className="sidebar-account">
          <div className="account-row">
            <span className="avatar avatar-small" title={user?.nombre}>{initials(user?.nombre)}</span>
            <div>
              <strong>{user?.nombre}</strong>
              <small>{user ? ROL_LABEL[user.rol] : ""}</small>
            </div>
          </div>
          <button onClick={signOut} title="Cerrar sesión">
            <LogOut size={17} /> <span>Cerrar sesión</span>
          </button>
        </div>
      </aside>
      <main className="main">
        <header className="topbar">
          <h1 className="module-title">{moduleTitle(location.pathname)}</h1>
          <div id="topbar-slot" className="topbar-slot" />
          <div className="top-actions">
            {can("abastecimiento") && (
              <button
                className={`notification ${location.pathname.startsWith("/alertas") ? "active" : ""}`}
                onClick={() => navigate("/alertas")}
                aria-label={alerts ? `${alerts} alertas de stock abiertas` : "Alertas de stock"}
                title={alerts ? `${alerts} alertas de stock abiertas` : "Alertas de stock: sin alertas abiertas"}
              >
                <BellRing size={18} />
                {alerts ? <b>{alerts > 99 ? "99+" : alerts}</b> : null}
              </button>
            )}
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
