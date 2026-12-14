import type { Role } from '@/features/auth/types'

/** Un proyecto archivado se sigue pudiendo consultar, pero ya no admite requerimientos nuevos. */
export type ProjectStatus = 'ACTIVE' | 'ARCHIVED'

export interface ProjectMember {
  id: number
  name: string
  role: Role
  active: boolean
}

/** Un proyecto: el sistema que se construye para un cliente, con las personas que pueden verlo. */
export interface Project {
  id: number
  name: string
  client: string | null
  description: string | null
  status: ProjectStatus
  members: ProjectMember[]
  createdAt: string
}

/** Lo mínimo de un proyecto, tal como viene dentro de un requerimiento o de un reporte. */
export interface ProjectRef {
  id: number
  name: string
  client: string | null
}

export interface ProjectInput {
  name: string
  client: string
  description: string
  memberIds: number[]
  archived?: boolean
}

/** Las cifras de un proyecto ahora mismo. */
export interface ProjectOverview {
  project: ProjectRef | null
  total: number
  pending: number
  inProgress: number
  closed: number
  /** De los cerrados, cuántos esperan todavía la conformidad del cliente. */
  awaitingApproval: number
  averageProgressOfOpen: number
  openRisks: number
  withoutRecentActivity: { id: number; code: string; title: string }[]
  daysWithoutActivity: number
  lastActivityAt: string | null
}
