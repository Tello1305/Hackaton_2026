import { ShieldAlert } from 'lucide-react'
import { Card } from '@/components/ui/card'
import { Progress } from '@/components/ui/progress'
import { useOverview } from '../hooks'

/**
 * Cómo va el conjunto de requerimientos ahora mismo: avance promedio, cuántos hay en cada estado
 * y qué necesita atención. Va encima de la lista y se refresca sola.
 */
export function OverviewStrip({ projectId }: { projectId?: number }) {
  const overview = useOverview(projectId)
  const data = overview.data
  // Sin requerimientos todavía no hay nada que resumir: la lista ya explica cómo empezar
  if (!data || data.total === 0) return null

  const stale = data.withoutRecentActivity.length
  const figures = [
    { label: data.pending === 1 ? 'Pendiente' : 'Pendientes', value: data.pending },
    { label: 'En progreso', value: data.inProgress },
    { label: data.closed === 1 ? 'Cerrado' : 'Cerrados', value: data.closed },
    { label: data.openRisks === 1 ? 'Riesgo abierto' : 'Riesgos abiertos', value: data.openRisks },
  ]

  return (
    <Card className="mb-5">
      <div className="grid items-center gap-x-10 gap-y-5 lg:grid-cols-[minmax(0,5fr)_minmax(0,6fr)]">
        <div>
          <p>
            <span className="tabular font-display text-5xl leading-none font-semibold tracking-tight">{data.averageProgressOfOpen}%</span>
            <span className="ml-2 text-muted">de avance promedio en lo que sigue abierto</span>
          </p>
          <Progress value={data.averageProgressOfOpen} label="Avance promedio de los requerimientos abiertos" className="mt-4 h-2.5" />
        </div>
        <dl className="grid grid-cols-2 gap-x-6 gap-y-4 sm:grid-cols-4">
          {figures.map((figure) => (
            <div key={figure.label}>
              <dd className="tabular font-display text-3xl leading-none font-semibold">{figure.value}</dd>
              <dt className="mt-1.5 text-sm text-muted">{figure.label}</dt>
            </div>
          ))}
        </dl>
      </div>
      {stale > 0 && (
        <p className="mt-5 flex items-start gap-1.5 border-t border-line pt-4 text-sm">
          <ShieldAlert className="mt-0.5 size-4 shrink-0 text-warning" aria-hidden />
          <span>
            {stale === 1 ? '1 requerimiento abierto lleva' : `${stale} requerimientos abiertos llevan`} más de {data.daysWithoutActivity} días sin actividad:{' '}
            {data.withoutRecentActivity.map((item) => `${item.code} ${item.title}`).join(', ')}.
          </span>
        </p>
      )}
    </Card>
  )
}
