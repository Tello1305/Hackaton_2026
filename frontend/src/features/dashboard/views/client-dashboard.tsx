import { BadgeCheck, ClipboardList, Hourglass, TrendingUp } from 'lucide-react'
import { Link } from 'react-router'
import { EmptyState } from '@/components/data/empty-state'
import { StatCard } from '@/components/data/stat-card'
import { Card, CardHeader } from '@/components/ui/card'
import { Progress } from '@/components/ui/progress'
import { Skeleton } from '@/components/ui/skeleton'
import { StatusBadge } from '@/features/requirements/components/badges'
import { UpdateTimeline } from '@/features/requirements/components/update-timeline'
import { useProgressFeed, useRequirements } from '@/features/requirements/hooks'
import { formatRelative } from '@/lib/format'
import { AttentionList } from '../components/attention-list'
import type { Dashboard } from '../types'

/**
 * Tablero del cliente: cómo va lo que pidió y qué espera una respuesta suya. Nada del trabajo interno del equipo.
 * El backend ya le entrega solo sus requerimientos, así que aquí no se filtra nada.
 */
export function ClientDashboard({ data }: { data: Dashboard }) {
  const requirements = useRequirements({ page: 0, size: 6, sort: 'updatedAt,desc' })
  const feed = useProgressFeed({ page: 0, size: 3 })
  const awaiting = data.attention.filter((item) => item.type === 'AWAITING_APPROVAL')

  return (
    <div className="grid grid-cols-1 gap-5">
      <div className="grid grid-cols-1 gap-5 sm:grid-cols-2 xl:grid-cols-4">
        <StatCard label="Mis requerimientos" value={String(data.total)} suffix={`${data.pending + data.inProgress} en curso`} icon={ClipboardList} tone="brand" />
        <StatCard label="Avance promedio" value={`${data.averageProgressOfOpen}%`} suffix="de lo que sigue en curso" icon={TrendingUp} tone="info" />
        <StatCard
          label="Esperan tu conformidad"
          value={String(data.awaitingApproval)}
          suffix={data.awaitingApproval === 0 ? 'nada pendiente de ti' : undefined}
          icon={Hourglass}
          tone={data.awaitingApproval > 0 ? 'warning' : 'success'}
        />
        <StatCard label="Terminados y conformes" value={String(data.approved)} icon={BadgeCheck} tone="success" />
      </div>

      {awaiting.length > 0 && (
        <AttentionList
          title="Esperan tu conformidad"
          description="El equipo ya los dio por terminados. Revísalos y da tu conformidad, o devuélvelos si falta algo."
          items={awaiting}
          emptyText=""
          actionLabel="Revisar"
        />
      )}

      <div className="grid grid-cols-1 items-start gap-5 xl:grid-cols-[minmax(0,5fr)_minmax(0,3fr)]">
        <Card>
          <CardHeader
            title="Cómo va cada uno"
            description="Los que tuvieron actividad más reciente."
            actions={
              <Link to="/requerimientos" className="text-sm font-medium text-brand-strong underline-offset-4 hover:underline">
                Ver todos
              </Link>
            }
          />
          {requirements.isPending ? (
            <Skeleton className="h-40 w-full" />
          ) : (
            <ul className="divide-y divide-line">
              {(requirements.data?.content ?? []).map((requirement) => (
                <li key={requirement.id} className="py-3 first:pt-0 last:pb-0">
                  <Link to={`/requerimientos/${requirement.id}`} className="group block">
                    <div className="flex flex-wrap items-center justify-between gap-x-4 gap-y-1">
                      <p className="min-w-0">
                        <span className="tabular text-sm text-muted">{requirement.code}</span>{' '}
                        <span className="font-medium underline-offset-4 group-hover:underline">{requirement.title}</span>
                      </p>
                      <StatusBadge status={requirement.status} awaitingApproval={requirement.awaitingApproval} approved={requirement.approvedAt !== null} />
                    </div>
                    <div className="mt-2 flex items-center gap-3">
                      <Progress value={requirement.progress} label={`Avance de ${requirement.code}`} className="h-2 flex-1" />
                      <span className="tabular w-10 text-right text-sm font-medium">{requirement.progress}%</span>
                    </div>
                    <p className="mt-1 text-xs text-muted">Última actividad {formatRelative(requirement.updatedAt)}</p>
                  </Link>
                </li>
              ))}
            </ul>
          )}
        </Card>

        <Card>
          <CardHeader title="Últimos avances" description="Lo más reciente que registró el equipo." />
          {feed.isPending ? (
            <Skeleton className="h-40 w-full" />
          ) : (feed.data?.content.length ?? 0) === 0 ? (
            <EmptyState title="Todavía no hay avances" description="Cuando el equipo registre uno, aparecerá aquí con sus evidencias." />
          ) : (
            <UpdateTimeline updates={feed.data?.content ?? []} showRequirement />
          )}
        </Card>
      </div>
    </div>
  )
}
