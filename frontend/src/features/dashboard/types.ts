import type { Priority } from '@/features/requirements/types'

/** Motivo por el que un requerimiento necesita atención. Debe coincidir con AttentionType del backend. */
export type AttentionType = 'RETURNED' | 'HIGH_RISK' | 'AWAITING_APPROVAL' | 'STALE' | 'NOT_STARTED'

export interface AttentionItem {
  type: AttentionType
  requirementId: number
  code: string
  title: string
  priority: Priority
  progress: number
  /** El texto de la devolución o del riesgo; vacío en los demás motivos. */
  detail: string | null
  /** Desde cuándo está así. */
  since: string | null
}

/**
 * Indicadores del tablero. El backend los calcula con lo que la persona puede ver:
 * la gerencia y el equipo técnico, todos los requerimientos; un cliente, solo los suyos.
 */
export interface Dashboard {
  total: number
  pending: number
  inProgress: number
  /** Cerrados por el equipo que esperan la conformidad del cliente. */
  awaitingApproval: number
  /** Cerrados y con la conformidad del cliente. */
  approved: number
  averageProgressOfOpen: number
  openRisks: number
  highRisks: number
  /** Abiertos sin actividad desde hace más de staleAfterDays días. */
  stale: number
  staleAfterDays: number
  /** Abiertos que el cliente devolvió y el equipo aún no ha vuelto a cerrar. */
  returned: number
  /** Días promedio desde el registro hasta el cierre. null si todavía no hay cerrados. */
  averageDaysToClose: number | null
  /** Días promedio que tarda el cliente en dar su conformidad. null si todavía no hay conformidades. */
  averageDaysToApprove: number | null
  /** Porcentaje de respuestas del cliente que fueron devoluciones. null si aún no ha respondido nada. */
  returnRate: number | null
  /** Minutos promedio desde que el equipo registra un avance hasta que el cliente lo ve. null si aún no vio ninguno. */
  averageMinutesToClientView: number | null
  /** Con cuántos avances se calculó ese promedio. */
  updatesSeenByClient: number
  /** Porcentaje de avances del periodo que llevan foto o video. null si no hay avances. */
  evidenceCoverage: number | null
  updatesLast7Days: number
  updatesPrevious7Days: number
  /** Avances por día, del más antiguo al más reciente; el último es hoy. */
  activity: { date: string; updates: number }[]
  /** Trabajo de cada persona del equipo en las últimas cinco semanas, por orden alfabético. Vacío para los clientes. */
  team: { name: string; updates: number; requirements: number }[]
  /** Lo que necesita atención, de más a menos urgente. */
  attention: AttentionItem[]
}
