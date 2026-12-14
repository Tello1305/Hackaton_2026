import { format, parseISO } from 'date-fns'
import { es } from 'date-fns/locale'
import { BarChart } from '@/components/charts/bar-chart'
import { Card, CardHeader } from '@/components/ui/card'
import type { Dashboard } from '../types'

/** Avances registrados cada día de las dos últimas semanas. Reemplaza el "mapa de calor" que antes se armaba a mano. */
export function ActivityChart({ activity, description }: { activity: Dashboard['activity']; description?: string }) {
  const total = activity.reduce((sum, day) => sum + day.updates, 0)
  const data = activity.map((day) => ({ day: format(parseISO(day.date), 'd MMM', { locale: es }), avances: day.updates }))
  return (
    <Card>
      <CardHeader title="Actividad" description={description ?? `${total} ${total === 1 ? 'avance' : 'avances'} en los últimos ${activity.length} días`} />
      {total === 0 ? (
        <p className="py-10 text-center text-sm text-muted">No se registraron avances en estos días.</p>
      ) : (
        <BarChart data={data} categoryKey="day" series={[{ key: 'avances', label: 'Avances' }]} height={220} wholeNumbers />
      )}
    </Card>
  )
}
