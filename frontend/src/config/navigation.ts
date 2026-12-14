import { Activity, ClipboardList, FileText, FolderKanban, LayoutDashboard, Sparkles, Users, type LucideIcon } from 'lucide-react'
import type { Role } from '@/features/auth/types'
import { MULTI_PROJECT } from './app'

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
  // Inicio es el tablero: cada rol ve el suyo (gerencia, equipo técnico o cliente)
  { label: 'Inicio', to: '/inicio', icon: LayoutDashboard },
  // La pantalla Proyectos solo se muestra si el sistema se usa con varios proyectos (config/app.ts)
  ...(MULTI_PROJECT ? [{ label: 'Proyectos', to: '/proyectos', icon: FolderKanban }] : []),
  { label: 'Requerimientos', to: '/requerimientos', icon: ClipboardList },
  // El cliente ya ve sus últimos avances en Inicio; el seguimiento por fechas es una herramienta del equipo
  { label: 'Seguimiento', to: '/seguimiento', icon: Activity, roles: ['ADMIN', 'SUPERVISOR'] },
  // Un reporte resume todos los requerimientos del proyecto: es solo para el equipo. El cliente ve solo los suyos.
  { label: 'Reportes', to: '/reportes', icon: FileText, roles: ['ADMIN', 'SUPERVISOR'] },
  { label: 'Asistente', to: '/asistente', icon: Sparkles },
  { label: 'Usuarios', to: '/usuarios', icon: Users, roles: ['ADMIN'] },
]
// Pantallas de ejemplo que siguen existiendo aunque no estén en el menú:
// /items (CRUD de ejemplo) y /componentes (catálogo de componentes).
