import { Navigate, Route, Routes, useLocation } from "react-router-dom";
import Layout from "./components/Layout";
import RoleGuard from "./components/RoleGuard";
import { useAuth } from "./context/AuthContext";
import { homeFor } from "./utils/permissions";
import Alerts from "./pages/Alerts";
import Assistant from "./pages/Assistant";
import Customers from "./pages/Customers";
import Dashboard from "./pages/Dashboard";
import Inventory from "./pages/Inventory";
import Login from "./pages/Login";
import Orders from "./pages/Orders";
import PointOfSale from "./pages/PointOfSale";
import Products from "./pages/Products";
import Providers from "./pages/Providers";
import Sales from "./pages/Sales";
import AdminLayout from "./pages/admin/AdminLayout";
import Audit from "./pages/admin/Audit";
import Branches from "./pages/admin/Branches";
import Categories from "./pages/admin/Categories";
import UsersPage from "./pages/admin/Users";

function CargandoSesion() {
  return (
    <div className="not-found">
      <p>Cargando sesión…</p>
    </div>
  );
}

function ProtectedLayout() {
  const { isAuthenticated, cargando } = useAuth();
  const location = useLocation();
  if (cargando) return <CargandoSesion />;
  return isAuthenticated ? <Layout /> : <Navigate to="/login" replace state={{ from: location.pathname }} />;
}

function Home() {
  const { rol } = useAuth();
  return <Navigate to={homeFor(rol)} replace />;
}

function NotFound() {
  return (
    <div className="not-found">
      <span>404</span>
      <h1>No encontramos esta página</h1>
      <p>La ruta solicitada no existe o fue movida.</p>
    </div>
  );
}

export default function App() {
  const { isAuthenticated, rol, cargando } = useAuth();
  if (cargando) return <CargandoSesion />;
  return (
    <Routes>
      <Route path="/login" element={isAuthenticated ? <Navigate to={homeFor(rol)} replace /> : <Login />} />
      <Route element={<ProtectedLayout />}>
        <Route index element={<Home />} />
        <Route path="/dashboard" element={<RoleGuard permiso="dashboard"><Dashboard /></RoleGuard>} />
        <Route path="/ventas/nueva" element={<RoleGuard permiso="registrarVentas"><PointOfSale /></RoleGuard>} />
        <Route path="/ventas" element={<RoleGuard permiso="registrarVentas"><Sales /></RoleGuard>} />
        <Route path="/inventario" element={<RoleGuard permiso="verInventario"><Inventory /></RoleGuard>} />
        <Route path="/alertas" element={<RoleGuard permiso="abastecimiento"><Alerts /></RoleGuard>} />
        <Route path="/ordenes" element={<RoleGuard permiso="abastecimiento"><Orders /></RoleGuard>} />
        <Route path="/productos" element={<RoleGuard permiso="verProductos"><Products /></RoleGuard>} />
        <Route path="/proveedores" element={<RoleGuard permiso="verProveedores"><Providers /></RoleGuard>} />
        <Route path="/clientes" element={<RoleGuard permiso="gestionarClientes"><Customers /></RoleGuard>} />
        <Route path="/asistente" element={<RoleGuard permiso="agenteInventario"><Assistant /></RoleGuard>} />
        <Route path="/admin" element={<AdminLayout />}>
          <Route path="sucursales" element={<RoleGuard permiso="gerente"><Branches /></RoleGuard>} />
          <Route path="categorias" element={<RoleGuard permiso="gestionarCatalogo"><Categories /></RoleGuard>} />
          <Route path="usuarios" element={<RoleGuard permiso="gerente"><UsersPage /></RoleGuard>} />
          <Route path="bitacora" element={<RoleGuard permiso="gerente"><Audit /></RoleGuard>} />
        </Route>
        <Route path="*" element={<NotFound />} />
      </Route>
    </Routes>
  );
}
