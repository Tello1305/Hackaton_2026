import { Activity, BadgeCheck, Camera, Clock, Hourglass, PauseCircle, Send, ShieldAlert, TrendingUp, Undo2 } from 'lucide-react'
import { StatCard } from '@/components/data/stat-card'
import { ActivityChart } from '../components/activity-chart'
import { AttentionList } from '../components/attention-list'
import { StatusGauge } from '../components/status-gauge'
import { TeamLoad } from '../components/team-load'
import type { Dashboard } from '../types'

/** Un número de días con un decimal como máximo: 2,5. */
const days = (value: number) => value.toLocaleString('es', { maximumFractionDigits: 1 })

/** Un tiempo en minutos, dicho en la unidad que mejor se lee: "12 min", "3,5 h" o "2 días". */
function duration(minutes: number): { value: string; unit: string } {
  if (minutes < 1) return { value: 'Menos de 1', unit: 'min' }
  if (minutes < 90) return { value: String(Math.round(minutes)), unit: 'min' }
  if (minutes < 48 * 60) return { value: days(minutes / 60), unit: 'h' }
  return { value: days(minutes / (60 * 24)), unit: 'días' }
}

/**
 * Tablero de la gerencia: cómo va el conjunto, qué necesita una decisión y cuánto tarda cada paso.
 * Arriba va el tiempo que tarda el cliente en enterarse de un avance: es el problema que resuelve el sistema.
 */
export function ManagementDashboard({ data }: { data: Dashboard }) {
  const closed = data.awaitingApproval + data.approved
  const weekDelta = data.updatesLast7Days - data.updatesPrevious7Days
  const notice = data.averageMinutesToClientView === null ? null : duration(data.averageMinutesToClientView)
  return (
    <div className="grid grid-cols-1 gap-5">
      <div className="grid grid-cols-1 gap-5 sm:grid-cols-2 xl:grid-cols-4">
        <StatCard
          label="Del avance a que el cliente lo ve"
          value={notice ? notice.value : 'Sin datos'}
          suffix={notice ? `${notice.unit} en promedio` : undefined}
          note={notice ? 'Antes: de 1 a 4 días, por correo' : 'Se mide cuando el cliente abre sus avances. Antes: de 1 a 4 días'}
          hint="Tiempo desde que el equipo registra un avance hasta que el cliente lo abre en el sistema."
          icon={Send}
          tone="brand"
        />
        <StatCard
          label="Avances con evidencia"
          value={data.evidenceCoverage === null ? 'Sin datos' : `${data.evidenceCoverage}%`}
          suffix={data.evidenceCoverage === null ? undefined : 'llevan foto o video'}
          hint="De los avances de las últimas cinco semanas, cuántos tienen al menos una foto o un video que los respalde."
          icon={Camera}
          tone={data.evidenceCoverage !== null && data.evidenceCoverage < 50 ? 'warning' : 'success'}
        />
        <StatCard
          label="Esperan conformidad"
          value={String(data.awaitingApproval)}
          suffix={closed === 0 ? 'ninguno cerrado aún' : `de ${closed} ${closed === 1 ? 'cerrado' : 'cerrados'}`}
          hint="Requerimientos que el equipo ya cerró y que el cliente todavía no aprueba ni devuelve."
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

      <section aria-label="Ritmo, tiempos y calidad de las entregas" className="grid grid-cols-1 gap-5 sm:grid-cols-2 xl:grid-cols-3">
        <StatCard label="Avance promedio" value={`${data.averageProgressOfOpen}%`} suffix="de lo que sigue abierto" icon={TrendingUp} tone="brand" />
        <StatCard
          label="Avances en los últimos 7 días"
          value={String(data.updatesLast7Days)}
          icon={Activity}
          tone="info"
          delta={
            weekDelta === 0
              ? undefined
              : {
                  direction: weekDelta > 0 ? 'up' : 'down',
                  text: `${Math.abs(weekDelta)} ${weekDelta > 0 ? 'más' : 'menos'} que en los 7 días anteriores`,
                  isGood: weekDelta > 0,
                }
          }
        />
        <StatCard
          label="Sin actividad"
          value={String(data.stale)}
          suffix={`más de ${data.staleAfterDays} días`}
          hint="Requerimientos en progreso que no reciben un avance desde hace más de una semana."
          icon={PauseCircle}
          tone={data.stale > 0 ? 'warning' : 'success'}
        />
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
          hint="Entregas que el cliente rechazó y volvieron a desarrollo, sobre todas las que revisó."
          icon={Undo2}
          tone={data.returnRate !== null && data.returnRate > 30 ? 'warning' : 'info'}
        />
      </section>
    </div>
  )
}
