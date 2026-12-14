import { GaugeChart } from '@/components/charts/gauge-chart'
import { Card, CardHeader } from '@/components/ui/card'
import type { Dashboard } from '../types'

/**
 * En qué estado está cada requerimiento. El porcentaje central son los que ya tienen la conformidad del cliente.
 * Los cuatro colores están comprobados para que se distingan también con daltonismo; cada tramo lleva su nombre y su cifra.
 */
export function StatusGauge({ data }: { data: Dashboard }) {
  const done = data.total === 0 ? 0 : Math.round((data.approved / data.total) * 100)
  return (
    <Card className="flex flex-col">
      <CardHeader title="Estado de los requerimientos" description={`${data.total} en total`} />
      <div className="my-auto">
        <GaugeChart
          value={done}
          label="Conformes"
          segments={[
            { label: 'Conformes', value: data.approved, color: '#1a7f2e' },
            { label: 'Esperan conformidad', value: data.awaitingApproval, color: '#c98a00' },
            { label: 'En progreso', value: data.inProgress, color: '#2a4be6' },
            { label: 'Pendientes', value: data.pending, color: '#c2569b' },
          ]}
        />
      </div>
    </Card>
  )
}
