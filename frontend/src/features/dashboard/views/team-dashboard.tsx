import { CircleDashed, CircleDot, ShieldAlert, Undo2 } from 'lucide-react'
import { StatCard } from '@/components/data/stat-card'
import { ActivityChart } from '../components/activity-chart'
import { AttentionList } from '../components/attention-list'
import type { Dashboard } from '../types'

/**
 * Tablero del equipo técnico: qué hay que atender ahora. Sin tiempos ni comparativas, que son de la gerencia.
 * Lo que solo espera al cliente (conformidades) va aparte, porque el equipo no puede hacer nada con eso.
 */
export function TeamDashboard({ data }: { data: Dashboard }) {
  const toDo = data.attention.filter((item) => item.type !== 'AWAITING_APPROVAL')
  const waitingForClient = data.attention.filter((item) => item.type === 'AWAITING_APPROVAL')
  return (
    <div className="grid grid-cols-1 gap-5">
      <div className="grid grid-cols-1 gap-5 sm:grid-cols-2 xl:grid-cols-4">
        <StatCard label="En progreso" value={String(data.inProgress)} suffix={`${data.averageProgressOfOpen}% de avance promedio`} icon={CircleDot} tone="brand" />
        <StatCard label="Pendientes" value={String(data.pending)} suffix="sin avances todavía" icon={CircleDashed} tone="info" />
        <StatCard
          label="Devueltos por el cliente"
          value={String(data.returned)}
          suffix={data.returned === 0 ? undefined : 'por corregir'}
          icon={Undo2}
          tone={data.returned > 0 ? 'warning' : 'success'}
        />
        <StatCard
          label="Riesgos abiertos"
          value={String(data.openRisks)}
          suffix={data.highRisks === 0 ? 'ninguno alto' : `${data.highRisks} ${data.highRisks === 1 ? 'alto' : 'altos'}`}
          icon={ShieldAlert}
          tone={data.highRisks > 0 ? 'warning' : 'success'}
        />
      </div>

      <div className="grid grid-cols-1 items-start gap-5 xl:grid-cols-[minmax(0,5fr)_minmax(0,3fr)]">
        <AttentionList
          title="Por atender"
          description="Primero lo devuelto y los riesgos altos; después lo parado y lo pendiente."
          items={toDo}
          emptyText="Nada por atender ahora mismo."
        />
        <div className="grid gap-5">
          <ActivityChart activity={data.activity} />
          {waitingForClient.length > 0 && (
            <AttentionList title="Esperan al cliente" description="Ya los cerraste; falta su conformidad." items={waitingForClient} emptyText="" actionLabel="Ver" />
          )}
        </div>
      </div>
    </div>
  )
}
