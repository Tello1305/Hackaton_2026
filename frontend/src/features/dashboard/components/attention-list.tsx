import { CircleDashed, Hourglass, PauseCircle, ShieldAlert, Undo2, type LucideIcon } from 'lucide-react'
import { Link } from 'react-router'
import { Badge, type BadgeTone } from '@/components/ui/badge'
import { Card, CardHeader } from '@/components/ui/card'
import { formatRelative } from '@/lib/format'
import type { AttentionItem, AttentionType } from '../types'

const LOOK: Record<AttentionType, { label: string; tone: BadgeTone; icon: LucideIcon }> = {
  RETURNED: { label: 'Devuelto por el cliente', tone: 'danger', icon: Undo2 },
  HIGH_RISK: { label: 'Riesgo alto', tone: 'danger', icon: ShieldAlert },
  AWAITING_APPROVAL: { label: 'Espera conformidad', tone: 'warning', icon: Hourglass },
  STALE: { label: 'Sin actividad', tone: 'warning', icon: PauseCircle },
  NOT_STARTED: { label: 'Sin empezar', tone: 'neutral', icon: CircleDashed },
}

interface AttentionListProps {
  title: string
  description?: string
  items: AttentionItem[]
  /** Qué decir cuando no hay nada en la lista. */
  emptyText: string
  /** Texto del enlace de cada fila. Por defecto, "Abrir". */
  actionLabel?: string
}

/**
 * Lista de requerimientos que necesitan atención, del más urgente al menos: por qué, desde cuándo y un enlace
 * para abrirlo. La usan los tres tableros; cada uno le pasa los motivos que le tocan a su rol.
 */
export function AttentionList({ title, description, items, emptyText, actionLabel = 'Abrir' }: AttentionListProps) {
  return (
    <Card>
      <CardHeader title={title} description={description} />
      {items.length === 0 ? (
        <p className="py-6 text-center text-sm text-muted">{emptyText}</p>
      ) : (
        <ul className="divide-y divide-line">
          {items.map((item) => {
            const { label, tone, icon: Icon } = LOOK[item.type]
            return (
              <li key={item.requirementId} className="flex flex-wrap items-start justify-between gap-x-4 gap-y-2 py-3 first:pt-0 last:pb-0">
                <div className="min-w-0 flex-1 basis-64">
                  <div className="flex flex-wrap items-center gap-x-2 gap-y-1">
                    <Badge tone={tone}>
                      <Icon aria-hidden />
                      {label}
                    </Badge>
                    {item.since && <span className="text-xs text-muted">{formatRelative(item.since)}</span>}
                  </div>
                  <p className="mt-1.5">
                    <span className="tabular text-sm text-muted">{item.code}</span> <span className="font-medium">{item.title}</span>
                  </p>
                  {item.detail && <p className="mt-0.5 line-clamp-2 text-sm text-muted">{item.detail}</p>}
                </div>
                <Link
                  to={`/requerimientos/${item.requirementId}`}
                  className="shrink-0 text-sm font-medium text-brand-strong underline-offset-4 hover:underline"
                  aria-label={`${actionLabel} ${item.code} ${item.title}`}
                >
                  {actionLabel}
                </Link>
              </li>
            )
          })}
        </ul>
      )}
    </Card>
  )
}
