import { format, parseISO } from 'date-fns'
import { es } from 'date-fns/locale'
import { useState } from 'react'
import { BarChart } from '@/components/charts/bar-chart'
import { CalendarHeatmap } from '@/components/charts/calendar-heatmap'
import { Card, CardHeader } from '@/components/ui/card'
import { cn } from '@/lib/utils'
import type { Dashboard } from '../types'

/** Días que muestra la vista de barras: las dos últimas semanas. El mapa de calor muestra todo el periodo. */
const BAR_DAYS = 14
const VIEWS = [
  { value: 'heatmap', label: 'Mapa de calor' },
  { value: 'bars', label: 'Barras' },
] as const

/**
 * Avances registrados cada día. Es el "mapa de calor" que antes se armaba a mano en Excel, ahora en vivo;
 * también se puede ver como barras.
 */
export function ActivityChart({ activity }: { activity: Dashboard['activity'] }) {
  const [view, setView] = useState<(typeof VIEWS)[number]['value']>('heatmap')
  const shown = view === 'bars' ? activity.slice(-BAR_DAYS) : activity
  const total = shown.reduce((sum, day) => sum + day.updates, 0)

  return (
    <Card>
      <CardHeader
        title="Actividad por día"
        description={`${total} ${total === 1 ? 'avance' : 'avances'} en los últimos ${shown.length} días`}
        actions={
          <div className="flex rounded-full bg-sunken p-0.5" role="group" aria-label="Cómo ver la actividad">
            {VIEWS.map((option) => (
              <button
                key={option.value}
                type="button"
                aria-pressed={view === option.value}
                onClick={() => setView(option.value)}
                className={cn('rounded-full px-3 py-1 text-sm transition-colors', view === option.value ? 'bg-raised font-medium text-ink shadow-sm' : 'text-muted hover:text-ink')}
              >
                {option.label}
              </button>
            ))}
          </div>
        }
      />
      {total === 0 ? (
        <p className="py-10 text-center text-sm text-muted">No se registraron avances en estos días.</p>
      ) : view === 'heatmap' ? (
        <CalendarHeatmap data={shown.map((day) => ({ date: day.date, value: day.updates }))} unit={['avance', 'avances']} />
      ) : (
        <BarChart
          data={shown.map((day) => ({ day: format(parseISO(day.date), 'd MMM', { locale: es }), avances: day.updates }))}
          categoryKey="day"
          series={[{ key: 'avances', label: 'Avances' }]}
          height={220}
          wholeNumbers
        />
      )}
    </Card>
  )
}
