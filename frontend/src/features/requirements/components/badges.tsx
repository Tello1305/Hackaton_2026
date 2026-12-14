import { BadgeCheck, CircleCheck, CircleDashed, CircleDot, Hourglass, ShieldAlert, ShieldCheck } from 'lucide-react'
import { Badge, type BadgeTone } from '@/components/ui/badge'
import { PRIORITY_LABELS, RISK_LEVEL_LABELS, STATUS_LABELS, type Priority, type RequirementStatus, type RiskLevel, type RiskStatus } from '../types'

const statusLook: Record<RequirementStatus, { tone: BadgeTone; icon: typeof CircleDot }> = {
  PENDING: { tone: 'neutral', icon: CircleDashed },
  IN_PROGRESS: { tone: 'info', icon: CircleDot },
  CLOSED: { tone: 'success', icon: CircleCheck },
}

interface StatusBadgeProps {
  status: RequirementStatus
  /** Cerrado por el equipo, sin la conformidad del cliente todavía. */
  awaitingApproval?: boolean
  /** El cliente ya dio su conformidad. */
  approved?: boolean
}

/**
 * Estado del requerimiento: pendiente, en progreso o cerrado. Un cerrado muestra además cómo va la conformidad
 * del cliente: "Espera conformidad" o "Conforme".
 */
export function StatusBadge({ status, awaitingApproval, approved }: StatusBadgeProps) {
  if (status === 'CLOSED' && awaitingApproval) {
    return (
      <Badge tone="warning">
        <Hourglass aria-hidden />
        Espera conformidad
      </Badge>
    )
  }
  if (status === 'CLOSED' && approved) {
    return (
      <Badge tone="success">
        <BadgeCheck aria-hidden />
        Conforme
      </Badge>
    )
  }
  const { tone, icon: Icon } = statusLook[status]
  return (
    <Badge tone={tone}>
      <Icon aria-hidden />
      {STATUS_LABELS[status]}
    </Badge>
  )
}

const priorityTones: Record<Priority, BadgeTone> = { HIGH: 'danger', MEDIUM: 'warning', LOW: 'neutral' }

export function PriorityBadge({ priority }: { priority: Priority }) {
  return <Badge tone={priorityTones[priority]}>Prioridad {PRIORITY_LABELS[priority].toLowerCase()}</Badge>
}

const riskTones: Record<RiskLevel, BadgeTone> = { HIGH: 'danger', MEDIUM: 'warning', LOW: 'neutral' }

export function RiskLevelBadge({ level }: { level: RiskLevel }) {
  return <Badge tone={riskTones[level]}>Nivel {RISK_LEVEL_LABELS[level].toLowerCase()}</Badge>
}

export function RiskStatusBadge({ status }: { status: RiskStatus }) {
  return status === 'OPEN' ? (
    <Badge tone="warning">
      <ShieldAlert aria-hidden />
      Abierto
    </Badge>
  ) : (
    <Badge tone="success">
      <ShieldCheck aria-hidden />
      Mitigado
    </Badge>
  )
}
