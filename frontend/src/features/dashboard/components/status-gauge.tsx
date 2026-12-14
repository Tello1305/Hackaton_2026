import { DonutChart } from '@/components/charts/donut-chart'
import { Card, CardHeader } from '@/components/ui/card'
import type { Dashboard } from '../types'

/** Cómo se reparten los requerimientos por estado: el total al centro y cada estado con su cifra y su porcentaje. */
export function StatusGauge({ data }: { data: Dashboard }) {
  return (
    <Card className="flex flex-col">
      <CardHeader title="Estado de los requerimientos" />
      <div className="my-auto">
        <DonutChart
          centerLabel={data.total === 1 ? 'Requerimiento' : 'Requerimientos'}
          height={170}
          data={[
            { name: 'En progreso', value: data.inProgress },
            { name: 'Pendientes', value: data.pending },
            { name: 'Esperan conformidad', value: data.awaitingApproval },
            { name: 'Conformes', value: data.approved },
          ]}
        />
      </div>
    </Card>
  )
}
