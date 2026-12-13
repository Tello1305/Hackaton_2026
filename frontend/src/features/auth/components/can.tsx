import type { ReactNode } from 'react'
import { useAuth } from '../auth-context'
import type { Role } from '../types'

/**
 * Muestra su contenido solo a ciertos roles. Úsalo para ocultar botones o secciones.
 *   <Can roles={['ADMIN', 'SUPERVISOR']}><Button>Eliminar</Button></Can>
 * Recuerda: ocultar un botón no es seguridad; el backend también debe validar el rol (@PreAuthorize).
 */
export function Can({ roles, children }: { roles: Role[]; children: ReactNode }) {
  const { hasRole } = useAuth()
  return hasRole(...roles) ? <>{children}</> : null
}
