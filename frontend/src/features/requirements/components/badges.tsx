import { CircleCheck, CircleDashed, CircleDot, ShieldAlert, ShieldCheck } from 'lucide-react'
import { Badge, type BadgeTone } from '@/components/ui/badge'
import { PRIORITY_LABELS, RISK_LEVEL_LABELS, STATUS_LABELS, type Priority, type RequirementStatus, type RiskLevel, type RiskStatus } from '../types'

const statusLook: Record<RequirementStatus, { tone: BadgeTone; icon: typeof CircleDot }> = {
  PENDING: { tone: 'neutral', icon: CircleDashed },
  IN_PROGRESS: { tone: 'info', icon: CircleDot },
  CLOSED: { tone: 'success', icon: CircleCheck },
}

/** Estado del requerimiento: pendiente, en progreso o cerrado. */
export function StatusBadge({ status }: { status: RequirementStatus }) {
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
