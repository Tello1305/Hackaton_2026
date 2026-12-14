import type { ComponentType } from 'react'

/** Convierte una importación diferida en lo que espera la propiedad "lazy" de una ruta. */
function page<M>(load: () => Promise<M>, pick: (module: M) => ComponentType) {
  return () => load().then((module) => ({ Component: pick(module) }))
}

/**
 * Las pantallas de la aplicación, cada una en su propio archivo descargable.
 * Se usan en app/router.tsx. Para agregar una pantalla, añade aquí una línea.
 */
export const pages = {
  register: page(() => import('@/features/auth/pages/register-page'), (m) => m.RegisterPage),
  dashboard: page(() => import('@/features/dashboard/pages/dashboard-page'), (m) => m.DashboardPage),
  projects: page(() => import('@/features/projects/pages/projects-page'), (m) => m.ProjectsPage),
  requirements: page(() => import('@/features/requirements/pages/requirements-page'), (m) => m.RequirementsPage),
  requirementDetail: page(() => import('@/features/requirements/pages/requirement-detail-page'), (m) => m.RequirementDetailPage),
  tracking: page(() => import('@/features/requirements/pages/tracking-page'), (m) => m.TrackingPage),
  reports: page(() => import('@/features/reports/pages/reports-page'), (m) => m.ReportsPage),
  reportDetail: page(() => import('@/features/reports/pages/report-detail-page'), (m) => m.ReportDetailPage),
  integrations: page(() => import('@/features/integrations/pages/integrations-page'), (m) => m.IntegrationsPage),
  items: page(() => import('@/features/items/pages/items-page'), (m) => m.ItemsPage),
  assistant: page(() => import('@/features/assistant/pages/assistant-page'), (m) => m.AssistantPage),
  profile: page(() => import('@/features/auth/pages/profile-page'), (m) => m.ProfilePage),
  components: page(() => import('@/features/showcase/pages/components-page'), (m) => m.ComponentsPage),
  users: page(() => import('@/features/users/pages/users-page'), (m) => m.UsersPage),
}

/**
 * Descarga por adelantado las pantallas más usadas, cuando el navegador está libre.
 * Así, al pulsar en el menú, la pantalla aparece al instante.
 */
export function prefetchMainPages() {
  const run = () => {
    void pages.dashboard()
    void pages.requirements()
    void pages.requirementDetail()
    void pages.tracking()
    void pages.reports()
  }
  if ('requestIdleCallback' in window) window.requestIdleCallback(run, { timeout: 3000 })
  else setTimeout(run, 1500)
}
