import type { ProjectRef } from '@/features/projects/types'
import type { Person, Priority, ProgressUpdate, RiskLevel } from '@/features/requirements/types'

/** Las cifras de un periodo. */
export interface ReportStats {
  updates: number
  requirementsWithProgress: number
  closed: number
  created: number
  openRisks: number
  mitigatedRisks: number
}

/** Un reporte tal como llega en la lista. periodStart es null cuando cubre desde el inicio del proyecto. */
export interface ReportSummary {
  id: number
  /** Proyecto del que trata el reporte. */
  project: ProjectRef | null
  name: string
  periodStart: string | null
  periodEnd: string
  aiGenerated: boolean
  updatesCount: number
  requirementsCount: number
  closedCount: number
  openRisksCount: number
  createdBy: Person
  createdAt: string
}

/** Lo que avanzó un requerimiento en el periodo. */
export interface RequirementProgress {
  requirementId: number
  code: string
  title: string
  priority: Priority
  percentBefore: number
  percentAfter: number
  /** Avances del periodo, del más antiguo al más reciente. */
  updates: ProgressUpdate[]
}

export interface ClosedRequirement {
  requirementId: number
  code: string
  title: string
  progress: number
  closedAt: string
  closedBy: Person | null
  closureNote: string | null
}

export interface NewRequirement {
  requirementId: number
  code: string
  title: string
  priority: Priority
  createdBy: Person
  createdAt: string
}

export interface OpenRisk {
  requirementId: number
  code: string
  title: string
  description: string
  level: RiskLevel
  mitigation: string | null
  createdAt: string
}

/** Un reporte completo: su resumen y todo lo que pasó en el periodo. */
export interface ReportDetail {
  id: number
  project: ProjectRef | null
  name: string
  periodStart: string | null
  periodEnd: string
  /** Texto plano. Las líneas que empiezan con "- " son puntos de una lista. */
  summary: string
  /** true si el resumen lo redactó la IA; false si es el resumen automático. */
  aiGenerated: boolean
  createdBy: Person
  createdAt: string
  stats: ReportStats
  progress: RequirementProgress[]
  closed: ClosedRequirement[]
  created: NewRequirement[]
  openRisks: OpenRisk[]
}

/** Qué cubriría un reporte generado ahora. */
export interface ReportPreview {
  periodStart: string | null
  periodEnd: string
  stats: ReportStats
  hasActivity: boolean
  aiAvailable: boolean
}

export interface ReportInput {
  /** Proyecto del que se genera el reporte. */
  projectId: number
  name?: string
  from?: string
  to?: string
}
