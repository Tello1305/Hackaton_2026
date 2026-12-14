import { createBrowserRouter, Navigate, Outlet } from 'react-router'
import { AppLayout } from '@/components/layout/app-layout'
import { Spinner } from '@/components/ui/spinner'
import { MULTI_PROJECT } from '@/config/app'
import { GuestRoute, ProtectedRoute } from '@/features/auth/components/protected-route'
import { LoginPage } from '@/features/auth/pages/login-page'
import { NotFoundPage } from '@/features/errors/pages/not-found-page'
import { Providers } from './providers'
import { pages } from './pages'

/**
 * MAPA DE PANTALLAS
 * Para agregar una pantalla: crea la página en features/<módulo>/pages, regístrala en app/pages.ts y añade su ruta aquí.
 * Si debe aparecer en el menú, agrégala también en config/navigation.ts.
 *
 * Cada pantalla se descarga la primera vez que se abre (lazy), no toda la aplicación de golpe:
 * así el primer ingreso es mucho más rápido. Mientras llega, se queda la pantalla anterior.
 */
export const router = createBrowserRouter([
  {
    element: (
      <Providers>
        <Outlet />
      </Providers>
    ),
    // Solo se ve un instante en el primer ingreso, mientras llega el código de la primera pantalla
    hydrateFallbackElement: <Spinner fullScreen label="Cargando" />,
    children: [
      // Sin sesión
      {
        element: <GuestRoute />,
        children: [
          { path: '/login', element: <LoginPage /> },
          { path: '/registro', lazy: pages.register },
        ],
      },
      // Con sesión (cualquier rol)
      {
        element: <ProtectedRoute />,
        children: [
          {
            element: <AppLayout />,
            children: [
              // Inicio: el tablero, distinto para cada rol
              { path: '/', element: <Navigate to="/inicio" replace /> },
              { path: '/inicio', lazy: pages.dashboard },
              MULTI_PROJECT ? { path: '/proyectos', lazy: pages.projects } : { path: '/proyectos', element: <Navigate to="/requerimientos" replace /> },
              { path: '/requerimientos', lazy: pages.requirements },
              { path: '/requerimientos/:id', lazy: pages.requirementDetail },
              { path: '/seguimiento', lazy: pages.tracking },
              // Solo el equipo (gerencia y equipo técnico) ve los reportes y las integraciones
              {
                element: <ProtectedRoute roles={['ADMIN', 'SUPERVISOR']} />,
                children: [
                  { path: '/reportes', lazy: pages.reports },
                  { path: '/reportes/:id', lazy: pages.reportDetail },
                  { path: '/integraciones', lazy: pages.integrations },
                ],
              },
              // Pantallas de ejemplo (no están en el menú)
              { path: '/panel', element: <Navigate to="/inicio" replace /> },
              { path: '/items', lazy: pages.items },
              { path: '/asistente', lazy: pages.assistant },
              { path: '/perfil', lazy: pages.profile },
              { path: '/componentes', lazy: pages.components },
              // Solo administradores
              {
                element: <ProtectedRoute roles={['ADMIN']} />,
                children: [{ path: '/usuarios', lazy: pages.users }],
              },
              { path: '*', element: <NotFoundPage /> },
            ],
          },
        ],
      },
    ],
  },
])
