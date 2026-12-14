import { BarChart } from '@/components/charts/bar-chart'
import { DotMatrixChart } from '@/components/charts/dot-matrix-chart'
import { Card, CardHeader } from '@/components/ui/card'
import type { Dashboard } from '../types'

/**
 * Carga de trabajo: en cuántos requerimientos registró avances cada persona en las últimas semanas.
 * Va por orden alfabético: sirve para repartir el trabajo, no para comparar a las personas.
 */
export function TeamLoad({ team }: { team: Dashboard['team'] }) {
  // Solo el primer nombre: cabe debajo de cada columna
  const data = team.map((person) => ({ label: person.name.split(' ')[0], value: person.requirements }))
  const max = Math.max(0, ...data.map((person) => person.value))
  return (
    <Card className="flex flex-col">
      <CardHeader title="Carga de trabajo" description="Requerimientos que atendió cada persona en las últimas cinco semanas" />
      {data.length === 0 ? (
        <p className="py-10 text-center text-sm text-muted">Nadie registró avances en este periodo.</p>
      ) : max <= 6 ? (
        <div className="mt-auto">
          <DotMatrixChart data={data} unit={['requerimiento', 'requerimientos']} />
        </div>
      ) : (
        <BarChart data={data} categoryKey="label" series={[{ key: 'value', label: 'Requerimientos' }]} horizontal height={Math.max(160, data.length * 52)} wholeNumbers />
      )}
    </Card>
  )
}
