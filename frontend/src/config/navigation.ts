import { Blocks, LayoutDashboard, Package, Sparkles, Users, type LucideIcon } from 'lucide-react'
import type { Role } from '@/features/auth/types'

export interface NavItem {
  label: string
  /** Ruta a la que lleva (debe existir en app/router.tsx). */
  to: string
  icon: LucideIcon
  /** Roles que ven esta opción. Si se omite, la ven todos. */
  roles?: Role[]
}

/**
 * MENÚ LATERAL
 * Para agregar una pantalla al menú, añade una línea aquí (y su ruta en app/router.tsx).
 */
export const NAVIGATION: NavItem[] = [
  { label: 'Panel', to: '/', icon: LayoutDashboard },
  { label: 'Items', to: '/items', icon: Package },
  { label: 'Asistente', to: '/asistente', icon: Sparkles },
  { label: 'Usuarios', to: '/usuarios', icon: Users, roles: ['ADMIN'] },
  { label: 'Componentes', to: '/componentes', icon: Blocks },
]
