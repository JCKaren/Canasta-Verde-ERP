import type { DashboardFiltro, DashboardResponse, KpiResponse } from "../types";
import { request } from "./client";

export const dashboardApi = {
  generar: (filtro: DashboardFiltro) => request<DashboardResponse>("GET", "/dashboard", { params: filtro }),
  kpis: (filtro: DashboardFiltro) => request<KpiResponse[]>("GET", "/dashboard/kpis", { params: filtro }),
};
