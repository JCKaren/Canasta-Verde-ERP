import {
  BookOpen,
  Boxes,
  ClipboardList,
  FolderTree,
  LayoutGrid,
  Package,
  Receipt,
  ShoppingCart,
  Sparkles,
  Store,
  Truck,
  UserCog,
  Users,
  type LucideIcon,
} from "lucide-react";
import type { Permiso } from "../utils/permissions";

export type NavItem = { label: string; to: string; icon: LucideIcon; permiso: Permiso };

/**
 * Menú principal. Cada ítem solo aparece si el rol tiene el permiso (RNF-01: máximo 2 clics).
 * Las alertas de stock se abren desde la campana de la barra superior, que muestra cuántas hay abiertas.
 */
export const MAIN_MENU: NavItem[] = [
  { label: "Dashboard", to: "/dashboard", icon: LayoutGrid, permiso: "dashboard" },
  { label: "Punto de venta", to: "/ventas/nueva", icon: ShoppingCart, permiso: "registrarVentas" },
  { label: "Ventas", to: "/ventas", icon: Receipt, permiso: "registrarVentas" },
  { label: "Inventario", to: "/inventario", icon: Boxes, permiso: "verInventario" },
  { label: "Órdenes de compra", to: "/ordenes", icon: ClipboardList, permiso: "abastecimiento" },
  { label: "Productos", to: "/productos", icon: Package, permiso: "verProductos" },
  { label: "Proveedores", to: "/proveedores", icon: Truck, permiso: "verProveedores" },
  { label: "Clientes", to: "/clientes", icon: Users, permiso: "gestionarClientes" },
  { label: "Asistente IA", to: "/asistente", icon: Sparkles, permiso: "agenteInventario" },
];

export const ADMIN_MENU: NavItem[] = [
  { label: "Sucursales", to: "/admin/sucursales", icon: Store, permiso: "gerente" },
  { label: "Categorías", to: "/admin/categorias", icon: FolderTree, permiso: "gestionarCatalogo" },
  { label: "Usuarios", to: "/admin/usuarios", icon: UserCog, permiso: "gerente" },
  { label: "Bitácora", to: "/admin/bitacora", icon: BookOpen, permiso: "gerente" },
];
