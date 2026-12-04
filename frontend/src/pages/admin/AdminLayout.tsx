import { Navigate, NavLink, Outlet, useLocation } from "react-router-dom";
import { ADMIN_MENU } from "../../components/navigation";
import { PageHeader } from "../../components/ui";
import { useAuth } from "../../context/AuthContext";
import RoleGuard from "../../components/RoleGuard";

export default function AdminLayout() {
  const { can } = useAuth();
  const location = useLocation();
  const items = ADMIN_MENU.filter((item) => can(item.permiso));

  if (!items.length) return <RoleGuard permiso="gerente">{null}</RoleGuard>;
  if (location.pathname === "/admin" || location.pathname === "/admin/") return <Navigate to={items[0].to} replace />;

  return (
    <div>
      <PageHeader eyebrow="CONFIGURACIÓN" title="Administración" description="Sucursales, categorías, usuarios y bitácora de operaciones." />
      <div className="admin-layout">
        <aside className="admin-nav">
          {items.map(({ to, label, icon: Icon }) => (
            <NavLink key={to} to={to} className={({ isActive }) => (isActive ? "active" : "")}>
              <Icon />
              {label}
            </NavLink>
          ))}
        </aside>
        <div className="admin-content">
          <Outlet />
        </div>
      </div>
    </div>
  );
}
