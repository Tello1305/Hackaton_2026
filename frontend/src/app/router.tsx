import { createBrowserRouter, Navigate, Outlet } from 'react-router'
import { AppLayout } from '@/components/layout/app-layout'
import { MULTI_PROJECT } from '@/config/app'
import { AssistantPage } from '@/features/assistant/pages/assistant-page'
import { GuestRoute, ProtectedRoute } from '@/features/auth/components/protected-route'
import { LoginPage } from '@/features/auth/pages/login-page'
import { ProfilePage } from '@/features/auth/pages/profile-page'
import { RegisterPage } from '@/features/auth/pages/register-page'
import { DashboardPage } from '@/features/dashboard/pages/dashboard-page'
import { NotFoundPage } from '@/features/errors/pages/not-found-page'
import { ItemsPage } from '@/features/items/pages/items-page'
import { ProjectsPage } from '@/features/projects/pages/projects-page'
import { ReportDetailPage } from '@/features/reports/pages/report-detail-page'
import { ReportsPage } from '@/features/reports/pages/reports-page'
import { RequirementDetailPage } from '@/features/requirements/pages/requirement-detail-page'
import { RequirementsPage } from '@/features/requirements/pages/requirements-page'
import { TrackingPage } from '@/features/requirements/pages/tracking-page'
import { ComponentsPage } from '@/features/showcase/pages/components-page'
import { UsersPage } from '@/features/users/pages/users-page'
import { Providers } from './providers'

/**
 * MAPA DE PANTALLAS
 * Para agregar una pantalla: crea la página en features/<módulo>/pages y añade su ruta aquí.
 * Si debe aparecer en el menú, agrégala también en config/navigation.ts.
 */
export const router = createBrowserRouter([
  {
    element: (
      <Providers>
        <Outlet />
      </Providers>
    ),
    children: [
      // Sin sesión
      {
        element: <GuestRoute />,
        children: [
          { path: '/login', element: <LoginPage /> },
          { path: '/registro', element: <RegisterPage /> },
        ],
      },
      // Con sesión (cualquier rol)
      {
        element: <ProtectedRoute />,
        children: [
          {
            element: <AppLayout />,
            children: [
              // Inicio: la lista de requerimientos. Con varios proyectos (config/app.ts), la pantalla de proyectos.
              { path: '/', element: <Navigate to={MULTI_PROJECT ? '/proyectos' : '/requerimientos'} replace /> },
              { path: '/proyectos', element: MULTI_PROJECT ? <ProjectsPage /> : <Navigate to="/requerimientos" replace /> },
              { path: '/requerimientos', element: <RequirementsPage /> },
              { path: '/requerimientos/:id', element: <RequirementDetailPage /> },
              { path: '/seguimiento', element: <TrackingPage /> },
              // Solo el equipo (gerencia y equipo técnico) ve los reportes
              {
                element: <ProtectedRoute roles={['ADMIN', 'SUPERVISOR']} />,
                children: [
                  { path: '/reportes', element: <ReportsPage /> },
                  { path: '/reportes/:id', element: <ReportDetailPage /> },
                ],
              },
              // Pantallas de ejemplo (no están en el menú)
              { path: '/panel', element: <DashboardPage /> },
              { path: '/items', element: <ItemsPage /> },
              { path: '/asistente', element: <AssistantPage /> },
              { path: '/perfil', element: <ProfilePage /> },
              { path: '/componentes', element: <ComponentsPage /> },
              // Solo administradores
              {
                element: <ProtectedRoute roles={['ADMIN']} />,
                children: [{ path: '/usuarios', element: <UsersPage /> }],
              },
              { path: '*', element: <NotFoundPage /> },
            ],
          },
        ],
      },
    ],
  },
])
