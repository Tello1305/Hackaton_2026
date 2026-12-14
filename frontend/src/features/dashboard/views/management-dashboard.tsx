import { Activity, BadgeCheck, Clock, Hourglass, PauseCircle, ShieldAlert, TrendingUp, Undo2 } from 'lucide-react'
import { StatCard } from '@/components/data/stat-card'
import { ActivityChart } from '../components/activity-chart'
import { AttentionList } from '../components/attention-list'
import { StatusGauge } from '../components/status-gauge'
import { TeamLoad } from '../components/team-load'
import type { Dashboard } from '../types'

/** Un número de días con un decimal como máximo: 2,5. */
const days = (value: number) => value.toLocaleString('es', { maximumFractionDigits: 1 })

/**
 * Tablero de la gerencia: cómo va el conjunto, qué necesita una decisión y cuánto tarda cada paso.
 * Arriba el estado de hoy; abajo los tiempos, que es donde se pierde el plazo con el cliente.
 */
export function ManagementDashboard({ data }: { data: Dashboard }) {
  const closed = data.awaitingApproval + data.approved
  const weekDelta = data.updatesLast7Days - data.updatesPrevious7Days
  return (
    <div className="grid grid-cols-1 gap-5">
      <div className="grid grid-cols-1 gap-5 sm:grid-cols-2 xl:grid-cols-4">
        <StatCard label="Avance promedio" value={`${data.averageProgressOfOpen}%`} suffix="de lo que sigue abierto" icon={TrendingUp} tone="brand" />
        <StatCard
          label="Esperan conformidad"
          value={String(data.awaitingApproval)}
          suffix={closed === 0 ? 'ninguno cerrado aún' : `de ${closed} ${closed === 1 ? 'cerrado' : 'cerrados'}`}
          icon={Hourglass}
          tone="warning"
        />
        <StatCard
          label="Riesgos abiertos"
          value={String(data.openRisks)}
          suffix={data.highRisks === 0 ? 'ninguno alto' : `${data.highRisks} ${data.highRisks === 1 ? 'alto' : 'altos'}`}
          icon={ShieldAlert}
          tone={data.highRisks > 0 ? 'warning' : 'success'}
        />
        <StatCard
          label="Avances esta semana"
          value={String(data.updatesLast7Days)}
          icon={Activity}
          tone="info"
          delta={
            weekDelta === 0
              ? undefined
              : {
                  direction: weekDelta > 0 ? 'up' : 'down',
                  text: `${Math.abs(weekDelta)} ${weekDelta > 0 ? 'más' : 'menos'} que la semana anterior`,
                  isGood: weekDelta > 0,
                }
          }
        />
      </div>

      <div className="grid grid-cols-1 gap-5 xl:grid-cols-[minmax(0,5fr)_minmax(0,3fr)]">
        <AttentionList
          title="Necesita atención"
          description="Del más urgente al menos."
          items={data.attention}
          emptyText="Nada pendiente: ningún devuelto, ningún riesgo alto y nada parado."
        />
        <StatusGauge data={data} />
      </div>

      <div className="grid grid-cols-1 gap-5 xl:grid-cols-[minmax(0,5fr)_minmax(0,3fr)]">
        <ActivityChart activity={data.activity} />
        <TeamLoad team={data.team} />
      </div>

      <section aria-label="Tiempos y calidad de las entregas" className="grid grid-cols-1 gap-5 sm:grid-cols-2 xl:grid-cols-4">
        <StatCard
          label="Del pedido al cierre"
          value={data.averageDaysToClose === null ? 'Sin datos' : days(data.averageDaysToClose)}
          suffix={data.averageDaysToClose === null ? undefined : data.averageDaysToClose === 1 ? 'día en promedio' : 'días en promedio'}
          icon={Clock}
          tone="violet"
        />
        <StatCard
          label="Del cierre a la conformidad"
          value={data.averageDaysToApprove === null ? 'Sin datos' : days(data.averageDaysToApprove)}
          suffix={data.averageDaysToApprove === null ? undefined : data.averageDaysToApprove === 1 ? 'día en promedio' : 'días en promedio'}
          icon={BadgeCheck}
          tone="success"
        />
        <StatCard
          label="Entregas devueltas"
          value={data.returnRate === null ? 'Sin datos' : `${data.returnRate}%`}
          suffix={data.returnRate === null ? undefined : 'de lo revisado'}
          icon={Undo2}
          tone={data.returnRate !== null && data.returnRate > 30 ? 'warning' : 'info'}
        />
        <StatCard
          label="Sin actividad"
          value={String(data.stale)}
          suffix={`más de ${data.staleAfterDays} días`}
          icon={PauseCircle}
          tone={data.stale > 0 ? 'warning' : 'success'}
        />
      </section>
    </div>
  )
}
