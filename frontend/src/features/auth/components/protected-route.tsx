import { Navigate, Outlet, useLocation } from 'react-router'
import { Spinner } from '@/components/ui/spinner'
import { ForbiddenPage } from '@/features/errors/pages/forbidden-page'
import { useAuth } from '../auth-context'
import type { Role } from '../types'

/**
 * Protege un grupo de rutas.
 * - Sin sesión: envía al login y recuerda a dónde quería ir la persona.
 * - Con "roles": solo deja pasar a esos roles; al resto le muestra "Sin permiso".
 *
 *   <Route element={<ProtectedRoute />}>                      cualquier persona con sesión
 *   <Route element={<ProtectedRoute roles={['ADMIN']} />}>    solo administradores
 */
export function ProtectedRoute({ roles }: { roles?: Role[] }) {
  const { user, loading, loggedOut, hasRole } = useAuth()
  const location = useLocation()

  if (loading) return <Spinner fullScreen label="Comprobando la sesión" />
  if (!user) {
    // Si la sesión venció, tras entrar de nuevo se vuelve a esta misma pantalla; si se cerró a propósito, al panel
    const state = loggedOut ? undefined : { from: location.pathname + location.search }
    return <Navigate to="/login" replace state={state} />
  }
  if (roles && !hasRole(...roles)) return <ForbiddenPage />
  return <Outlet />
}

/** Lo contrario: rutas solo para quien NO tiene sesión (login, registro). */
export function GuestRoute() {
  const { user, loading } = useAuth()
  const location = useLocation()
  if (loading) return <Spinner fullScreen label="Comprobando la sesión" />
  if (user) {
    const from = (location.state as { from?: string } | null)?.from
    return <Navigate to={from ?? '/'} replace />
  }
  return <Outlet />
}
