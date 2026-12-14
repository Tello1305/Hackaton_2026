import type { ProjectRef } from '@/features/projects/types'
import type { PageParams } from '@/types/api'

/** Prioridad que el cliente le da a un requerimiento. Debe coincidir con el enum Priority del backend. */
export const PRIORITIES = ['HIGH', 'MEDIUM', 'LOW'] as const
export type Priority = (typeof PRIORITIES)[number]
export const PRIORITY_LABELS: Record<Priority, string> = { HIGH: 'Alta', MEDIUM: 'Media', LOW: 'Baja' }

/**
 * Estado de un requerimiento. Cambia solo: pendiente -> en progreso (al primer avance) -> cerrado (lo cierra el equipo).
 * Un cerrado espera la conformidad del cliente: si la da, queda conforme; si lo devuelve, vuelve a estar en progreso.
 */
export const STATUSES = ['PENDING', 'IN_PROGRESS', 'CLOSED'] as const
export type RequirementStatus = (typeof STATUSES)[number]
export const STATUS_LABELS: Record<RequirementStatus, string> = { PENDING: 'Pendiente', IN_PROGRESS: 'En progreso', CLOSED: 'Cerrado' }

export const RISK_LEVELS = ['HIGH', 'MEDIUM', 'LOW'] as const
export type RiskLevel = (typeof RISK_LEVELS)[number]
export const RISK_LEVEL_LABELS: Record<RiskLevel, string> = { HIGH: 'Alto', MEDIUM: 'Medio', LOW: 'Bajo' }

export type RiskStatus = 'OPEN' | 'MITIGATED'

export interface Person {
  id: number
  name: string
}

/**
 * Imagen o video adjunto a un avance o a un requerimiento. "url" es la ruta del archivo en el backend;
 * si "external" es true, es un enlace a otro sitio y no un archivo subido.
 */
export interface Evidence {
  id: string
  fileName: string
  contentType: string
  size: number
  video: boolean
  external: boolean
  url: string
}

/** Un avance: qué se hizo, en qué porcentaje quedó el requerimiento y sus evidencias. */
export interface ProgressUpdate {
  id: number
  requirementId: number
  requirementCode: string
  requirementTitle: string
  projectName: string | null
  description: string
  percent: number
  author: Person
  createdAt: string
  evidences: Evidence[]
}

export interface Risk {
  id: number
  requirementId: number
  description: string
  level: RiskLevel
  status: RiskStatus
  mitigation: string | null
  createdBy: Person
  createdAt: string
  mitigatedAt: string | null
}

/** Un requerimiento tal como llega en la lista. */
export interface Requirement {
  id: number
  code: string
  /** Proyecto al que pertenece. */
  project: ProjectRef | null
  title: string
  description: string | null
  priority: Priority
  status: RequirementStatus
  progress: number
  openRisks: number
  createdBy: Person
  createdAt: string
  updatedAt: string
  closedAt: string | null
  /** true si el equipo ya lo cerró y falta la conformidad del cliente. */
  awaitingApproval: boolean
  /** Cuándo dio el cliente su conformidad. */
  approvedAt: string | null
}

/** Una respuesta del cliente a un requerimiento terminado: conformidad o devolución (con su motivo). */
export interface ClientReview {
  id: number
  decision: 'APPROVED' | 'RETURNED'
  comment: string | null
  author: Person
  createdAt: string
}

/** Un requerimiento completo, con su historial de avances, sus riesgos y su cierre. */
export interface RequirementDetail extends Omit<Requirement, 'openRisks'> {
  closedBy: Person | null
  closureNote: string | null
  approvedBy: Person | null
  /** Conformidades y devoluciones del cliente, de la más reciente a la más antigua. */
  reviews: ClientReview[]
  /** Imágenes y videos que adjuntó quien lo pidió (el "antes"). */
  attachments: Evidence[]
  updates: ProgressUpdate[]
  risks: Risk[]
}

export interface RequirementInput {
  /** Proyecto al que pertenece. Se elige al registrar y ya no cambia. */
  projectId: number
  title: string
  description: string
  priority: Priority
}

export interface ProgressInput {
  description: string
  percent: number
  files: File[]
  /** Enlaces a imágenes o videos que ya están en internet. */
  links: string[]
}

export interface RiskInput {
  description: string
  level: RiskLevel
  mitigation: string
}

/** Rango de fechas en formato "2026-12-14". Vacío = sin límite. */
export interface DateRange {
  from: string
  to: string
}

export interface RequirementFilters extends PageParams {
  search?: string
  status?: RequirementStatus
  priority?: Priority
  from?: string
  to?: string
  /** Solo los de este proyecto. Vacío = todos los proyectos que la persona puede ver. */
  projectId?: number
  /** true = solo los cerrados que esperan la conformidad del cliente. */
  awaitingApproval?: boolean
}

export interface FeedFilters extends PageParams {
  from?: string
  to?: string
  projectId?: number
}

/** Formatos y límites de las evidencias. Deben coincidir con RequirementService en el backend. */
export const EVIDENCE_TYPES = ['image/png', 'image/jpeg', 'image/webp', 'image/gif', 'video/mp4', 'video/webm', 'video/quicktime']
export const EVIDENCE_MAX_FILES = 6
export const EVIDENCE_MAX_MB = 25
export const EVIDENCE_MAX_LINKS = 6
