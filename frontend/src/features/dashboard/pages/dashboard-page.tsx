import { Briefcase, ChartNoAxesColumn, Clock, UsersRound } from 'lucide-react'
import { useState } from 'react'
import { DonutChart } from '@/components/charts/donut-chart'
import { DotMatrixChart } from '@/components/charts/dot-matrix-chart'
import { GaugeChart } from '@/components/charts/gauge-chart'
import { TrendChart } from '@/components/charts/trend-chart'
import { StatCard } from '@/components/data/stat-card'
import { PageHeader } from '@/components/layout/page-header'
import { Badge } from '@/components/ui/badge'
import { Card, CardHeader } from '@/components/ui/card'
import { Select } from '@/components/ui/select'
import { ProjectSummary } from '../components/project-summary'
import { TodayTasks } from '../components/today-tasks'
import { hoursByArea, monthlyActivity, progressSummary, workload } from '../data/demo-data'

const periodOptions = [
  { value: '30', label: 'Últimos 30 días' },
  { value: '90', label: 'Últimos 3 meses' },
  { value: '365', label: 'Último año' },
]

/**
 * PANEL PRINCIPAL
 * Hoy muestra datos de ejemplo (features/dashboard/data/demo-data.ts).
 * Cada bloque es un componente independiente: se puede quitar, mover o conectar a datos reales por separado.
 */
export function DashboardPage() {
  const [period, setPeriod] = useState('30')

  return (
    <>
      <PageHeader
        title="Panel"
        description="Resumen general de la operación."
        actions={
          <>
            <Badge tone="warning">Datos de ejemplo</Badge>
            <Select appearance="pill" aria-label="Periodo" options={periodOptions} value={period} onValueChange={setPeriod} />
          </>
        }
      />

      <div className="grid grid-cols-1 gap-5">
        {/* Indicadores */}
        <div className="grid grid-cols-1 gap-5 sm:grid-cols-2 xl:grid-cols-4">
          <StatCard label="Ingresos totales" value="S/ 53,009" icon={ChartNoAxesColumn} tone="violet" delta={{ direction: 'up', text: '12 % más que el mes pasado', isGood: true }} />
          <StatCard label="Proyectos" value="95" suffix="/ 100" icon={Briefcase} tone="brand" delta={{ direction: 'down', text: '10 % menos que el mes pasado', isGood: false }} />
          <StatCard label="Horas registradas" value="1,022" suffix="/ 1,300 h" icon={Clock} tone="info" delta={{ direction: 'up', text: '8 % más que el mes pasado', isGood: true }} />
          <StatCard label="Personas asignadas" value="101" suffix="/ 120" icon={UsersRound} tone="warning" delta={{ direction: 'up', text: '2 % más que el mes pasado', isGood: true }} />
        </div>

        {/* Tabla + medidor */}
        <div className="grid grid-cols-1 gap-5 xl:grid-cols-[minmax(0,5fr)_minmax(0,3fr)]">
          <ProjectSummary />
          <Card className="flex flex-col">
            <CardHeader title="Avance general" />
            <div className="my-auto">
            <GaugeChart
              value={progressSummary.completedPercent}
              label="Completado"
              segments={[
                { label: 'Completados', value: progressSummary.completed, color: 'var(--color-success)' },
                { label: 'Retrasados', value: progressSummary.delayed, color: '#e0a100' },
                { label: 'En curso', value: progressSummary.ongoing, color: 'var(--color-brand)' },
              ]}
            />
            </div>
          </Card>
        </div>

        {/* Tareas + carga de trabajo */}
        <div className="grid grid-cols-1 gap-5 xl:grid-cols-[minmax(0,5fr)_minmax(0,3fr)]">
          <TodayTasks />
          <Card className="flex flex-col">
            <CardHeader title="Carga por persona" description="Proyectos asignados a cada integrante" />
            <div className="mt-auto">
              <DotMatrixChart data={workload} unit={['proyecto', 'proyectos']} />
            </div>
          </Card>
        </div>

        {/* Gráficos */}
        <div className="grid grid-cols-1 gap-5 xl:grid-cols-[minmax(0,5fr)_minmax(0,3fr)]">
          <Card>
            <CardHeader title="Actividad mensual" description="Tareas creadas y cerradas en los últimos seis meses" />
            <TrendChart
              data={monthlyActivity}
              xKey="month"
              kind="line"
              series={[
                { key: 'created', label: 'Creadas' },
                { key: 'closed', label: 'Cerradas' },
              ]}
            />
          </Card>
          <Card className="flex flex-col">
            <CardHeader title="Horas por área" />
            <div className="my-auto">
              <DonutChart data={hoursByArea} centerLabel="Horas" height={170} />
            </div>
          </Card>
        </div>
      </div>
    </>
  )
}
