import { BarChart } from '@/components/charts/bar-chart'
import { DotMatrixChart } from '@/components/charts/dot-matrix-chart'
import { Card, CardHeader } from '@/components/ui/card'
import type { Dashboard } from '../types'

/** Cuántos avances registró cada persona del equipo en los últimos 30 días. */
export function TeamLoad({ team }: { team: Dashboard['team'] }) {
  // Solo el primer nombre: cabe debajo de cada columna
  const data = team.map((person) => ({ label: person.name.split(' ')[0], value: person.updates }))
  const max = Math.max(0, ...data.map((person) => person.value))
  return (
    <Card className="flex flex-col">
      <CardHeader title="Trabajo del equipo" description="Avances registrados por persona en los últimos 30 días" />
      {data.length === 0 ? (
        <p className="py-10 text-center text-sm text-muted">Nadie registró avances en este periodo.</p>
      ) : max <= 6 ? (
        // Pocos avances: un círculo por avance se lee de un vistazo
        <div className="mt-auto">
          <DotMatrixChart data={data} unit={['avance', 'avances']} />
        </div>
      ) : (
        <BarChart data={data} categoryKey="label" series={[{ key: 'value', label: 'Avances' }]} horizontal height={Math.max(160, data.length * 52)} wholeNumbers />
      )}
    </Card>
  )
}
