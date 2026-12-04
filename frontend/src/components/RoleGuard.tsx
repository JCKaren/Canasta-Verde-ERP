import { ShieldX } from "lucide-react";
import type { ReactNode } from "react";
import { Link } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import { homeFor, type Permiso } from "../utils/permissions";

/** Protege una ruta por rol. Si el rol no tiene el permiso, muestra la página de acceso denegado. */
export default function RoleGuard({ permiso, children }: Readonly<{ permiso: Permiso; children: ReactNode }>) {
  const { can, rol } = useAuth();
  if (can(permiso)) return <>{children}</>;
  return (
    <div className="not-found">
      <ShieldX size={56} />
      <h1>No tiene permisos para ver este módulo</h1>
      <p>Su rol no tiene acceso a esta sección. Si cree que es un error, contacte al gerente.</p>
      <Link className="btn btn-primary btn-md" to={homeFor(rol)}>
        Ir a mi inicio
      </Link>
    </div>
  );
}
