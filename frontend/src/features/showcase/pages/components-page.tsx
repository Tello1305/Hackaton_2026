import type { ColumnDef } from '@tanstack/react-table'
import { Boxes, Download, Plus, Timer, Trash2, Wallet } from 'lucide-react'
import { useState, type ReactNode } from 'react'
import { toast } from 'sonner'
import { BarChart } from '@/components/charts/bar-chart'
import { DonutChart } from '@/components/charts/donut-chart'
import { DotMatrixChart } from '@/components/charts/dot-matrix-chart'
import { GaugeChart } from '@/components/charts/gauge-chart'
import { Sparkline } from '@/components/charts/sparkline'
import { TrendChart } from '@/components/charts/trend-chart'
import { DataTable } from '@/components/data/data-table'
import { EmptyState } from '@/components/data/empty-state'
import { ErrorState } from '@/components/data/error-state'
import { ProgressRing } from '@/components/data/progress-ring'
import { SearchInput } from '@/components/data/search-input'
import { StatCard } from '@/components/data/stat-card'
import { PageHeader } from '@/components/layout/page-header'
import { Alert } from '@/components/ui/alert'
import { Avatar } from '@/components/ui/avatar'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardHeader } from '@/components/ui/card'
import { Checkbox } from '@/components/ui/checkbox'
import { ConfirmDialog } from '@/components/ui/confirm-dialog'
import { Dialog } from '@/components/ui/dialog'
import { FormField } from '@/components/ui/form-field'
import { Input, Textarea } from '@/components/ui/input'
import { Pagination } from '@/components/ui/pagination'
import { Progress } from '@/components/ui/progress'
import { Select } from '@/components/ui/select'
import { Skeleton } from '@/components/ui/skeleton'
import { Spinner } from '@/components/ui/spinner'
import { Switch } from '@/components/ui/switch'
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs'
import { Tooltip } from '@/components/ui/tooltip'
import { formatCurrency } from '@/lib/format'

/* Datos inventados solo para mostrar los componentes */
const sales = [
  { month: 'Ene', ventas: 4200, costos: 2600 },
  { month: 'Feb', ventas: 4800, costos: 2900 },
  { month: 'Mar', ventas: 4500, costos: 3100 },
  { month: 'Abr', ventas: 5600, costos: 3200 },
  { month: 'May', ventas: 6100, costos: 3500 },
  { month: 'Jun', ventas: 7300, costos: 3900 },
]
const byArea = [
  { area: 'Planta norte', abiertas: 12, cerradas: 30 },
  { area: 'Planta sur', abiertas: 8, cerradas: 22 },
  { area: 'Almacén', abiertas: 15, cerradas: 11 },
  { area: 'Logística', abiertas: 5, cerradas: 18 },
]
const shares = [
  { name: 'Preventivo', value: 48 },
  { name: 'Correctivo', value: 27 },
  { name: 'Inspección', value: 16 },
  { name: 'Otros', value: 9 },
]
interface Row {
  code: string
  name: string
  amount: number
}
const rows: Row[] = [
  { code: 'A-102', name: 'Compresor de aire', amount: 12800 },
  { code: 'B-047', name: 'Banda transportadora', amount: 34150.5 },
  { code: 'C-310', name: 'Tablero eléctrico', amount: 8990 },
]
const columns: ColumnDef<Row>[] = [
  { header: 'Código', accessorKey: 'code' },
  { header: 'Nombre', accessorKey: 'name' },
  { header: 'Monto', accessorKey: 'amount', meta: { align: 'right' }, cell: ({ row }) => formatCurrency(row.original.amount) },
]

/**
 * CATÁLOGO DE COMPONENTES
 * Todas las piezas disponibles, funcionando. Bajo cada título está la ruta del archivo
 * para copiar el import. Esta pantalla es solo de consulta: se puede quitar del menú antes de la demo.
 */
export function ComponentsPage() {
  const [dialogOpen, setDialogOpen] = useState(false)
  const [confirmOpen, setConfirmOpen] = useState(false)
  const [search, setSearch] = useState('')
  const [option, setOption] = useState('a')
  const [enabled, setEnabled] = useState(true)
  const [checked, setChecked] = useState(true)
  const [page, setPage] = useState(0)

  return (
    <>
      <PageHeader title="Componentes" description="Catálogo de las piezas listas para armar cualquier pantalla. Cada bloque indica el archivo donde vive." />

      <div className="grid grid-cols-1 gap-5">
        <Section title="Botones" path="components/ui/button.tsx">
          <Row>
            <Button>Principal</Button>
            <Button variant="brand">De marca</Button>
            <Button variant="secondary">Secundario</Button>
            <Button variant="ghost">Discreto</Button>
            <Button variant="danger">
              <Trash2 />
              Eliminar
            </Button>
            <Button variant="link">Enlace</Button>
          </Row>
          <Row>
            <Button size="sm">Pequeño</Button>
            <Button>
              <Plus />
              Con icono
            </Button>
            <Button size="lg">Grande</Button>
            <Button loading>Guardando</Button>
            <Button disabled>Deshabilitado</Button>
            <Tooltip label="Descargar">
              <Button variant="secondary" size="icon" aria-label="Descargar">
                <Download />
              </Button>
            </Tooltip>
          </Row>
        </Section>

        <Section title="Etiquetas, avatares y avisos" path="components/ui/badge.tsx, avatar.tsx, alert.tsx">
          <Row>
            <Badge>Neutra</Badge>
            <Badge tone="success">Completado</Badge>
            <Badge tone="warning">Retrasado</Badge>
            <Badge tone="danger">En riesgo</Badge>
            <Badge tone="info">Informativa</Badge>
            <Badge tone="brand">En curso</Badge>
            <Avatar name="Ana Pérez" size="sm" />
            <Avatar name="Luis Gómez" />
            <Avatar name="Sara Díaz" size="lg" />
          </Row>
          <div className="grid grid-cols-1 gap-3 md:grid-cols-2">
            <Alert tone="info">Hay una versión nueva del reporte.</Alert>
            <Alert tone="success">Los cambios se guardaron.</Alert>
            <Alert tone="warning" title="Revisa los datos">
              Dos registros no tienen responsable.
            </Alert>
            <Alert tone="danger" title="No se pudo guardar">
              El nombre ya está en uso. Elige otro.
            </Alert>
          </div>
          <Row>
            <Button variant="secondary" onClick={() => toast.success('Guardado')}>
              Aviso de éxito
            </Button>
            <Button variant="secondary" onClick={() => toast.error('No se pudo guardar')}>
              Aviso de error
            </Button>
          </Row>
        </Section>

        <Section title="Formularios" path="components/ui/form-field.tsx, input.tsx, select.tsx, switch.tsx, checkbox.tsx">
          <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
            <FormField label="Nombre" hint="Como aparecerá en los reportes">
              <Input placeholder="Compresor de aire" />
            </FormField>
            <FormField label="Código" error="Ese código ya existe. Usa otro.">
              <Input defaultValue="A-102" />
            </FormField>
            <FormField label="Tipo">
              <Select
                options={[
                  { value: 'a', label: 'Preventivo' },
                  { value: 'b', label: 'Correctivo' },
                ]}
                value={option}
                onValueChange={setOption}
              />
            </FormField>
            <FormField label="Observaciones">
              <Textarea placeholder="Detalles que deba conocer el equipo" />
            </FormField>
          </div>
          <Row>
            <label className="flex items-center gap-2 text-sm">
              <Switch checked={enabled} onCheckedChange={setEnabled} />
              Notificaciones
            </label>
            <label className="flex items-center gap-2 text-sm">
              <Checkbox checked={checked} onCheckedChange={(value) => setChecked(value === true)} />
              Marcar como urgente
            </label>
            <SearchInput value={search} onChange={setSearch} placeholder="Buscar por nombre" className="w-64" />
          </Row>
        </Section>

        <Section title="Indicadores" path="components/data/stat-card.tsx, progress-ring.tsx, components/ui/progress.tsx, components/charts/sparkline.tsx">
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
            <StatCard label="Ingresos" value="S/ 53,009" icon={Wallet} tone="violet" delta={{ direction: 'up', text: '12 % más que el mes pasado', isGood: true }} />
            <StatCard label="Equipos" value="95" suffix="/ 100" icon={Boxes} tone="brand" delta={{ direction: 'down', text: '3 fuera de servicio', isGood: false }} />
            <StatCard label="Tiempo medio" value="4.2" suffix="h" icon={Timer} tone="info" />
            <div className="rounded-card bg-canvas p-5">
              <p className="text-sm text-muted">Tendencia semanal</p>
              <p className="tabular mt-1 font-display text-3xl leading-none font-semibold">1,284</p>
              <div className="mt-3">
                <Sparkline data={[12, 18, 15, 22, 19, 27, 31]} label="Tendencia semanal al alza" />
              </div>
            </div>
          </div>
          <Row>
            <ProgressRing value={100} tone="success" />
            <ProgressRing value={65} tone="warning" />
            <ProgressRing value={35} tone="danger" />
            <ProgressRing value={50} />
            <Progress value={72} label="Avance" className="w-56" />
            <Spinner />
          </Row>
        </Section>

        <Section title="Tabla de datos" path="components/data/data-table.tsx, components/ui/pagination.tsx">
          <DataTable caption="Ejemplo de tabla" columns={columns} data={rows} />
          <Pagination page={page} totalPages={4} totalElements={37} onPageChange={setPage} />
        </Section>

        <div className="grid grid-cols-1 gap-5 xl:grid-cols-2">
          <Section title="Evolución: área" path="components/charts/trend-chart.tsx">
            <TrendChart data={sales} xKey="month" series={[{ key: 'ventas', label: 'Ventas' }]} valueFormatter={formatCurrency} />
          </Section>
          <Section title="Evolución: líneas" path='components/charts/trend-chart.tsx (kind="line")'>
            <TrendChart
              data={sales}
              xKey="month"
              kind="line"
              series={[
                { key: 'ventas', label: 'Ventas' },
                { key: 'costos', label: 'Costos' },
              ]}
              valueFormatter={formatCurrency}
            />
          </Section>
          <Section title="Barras" path="components/charts/bar-chart.tsx">
            <BarChart
              data={byArea}
              categoryKey="area"
              series={[
                { key: 'abiertas', label: 'Abiertas' },
                { key: 'cerradas', label: 'Cerradas' },
              ]}
            />
          </Section>
          <Section title="Barras apiladas y horizontales" path="components/charts/bar-chart.tsx (stacked, horizontal)">
            <BarChart
              data={byArea}
              categoryKey="area"
              stacked
              horizontal
              series={[
                { key: 'abiertas', label: 'Abiertas' },
                { key: 'cerradas', label: 'Cerradas' },
              ]}
            />
          </Section>
          <Section title="Partes de un total" path="components/charts/donut-chart.tsx">
            <DonutChart data={shares} centerLabel="Órdenes" />
          </Section>
          <Section title="Medidor" path="components/charts/gauge-chart.tsx">
            <GaugeChart
              value={64}
              label="Cumplimiento"
              segments={[
                { label: 'A tiempo', value: 64, color: 'var(--color-success)' },
                { label: 'Con retraso', value: 21, color: '#e0a100' },
                { label: 'Pendientes', value: 15, color: 'var(--color-brand)' },
              ]}
            />
          </Section>
          <Section title="Conteo por columnas" path="components/charts/dot-matrix-chart.tsx">
            <DotMatrixChart
              data={[
                { label: 'Lun', value: 3 },
                { label: 'Mar', value: 6 },
                { label: 'Mié', value: 4 },
                { label: 'Jue', value: 8 },
                { label: 'Vie', value: 5 },
              ]}
              unit={['orden', 'órdenes']}
            />
          </Section>
          <Section title="Pestañas" path="components/ui/tabs.tsx">
            <Tabs defaultValue="uno">
              <TabsList>
                <TabsTrigger value="uno" count={4}>
                  Pendientes
                </TabsTrigger>
                <TabsTrigger value="dos" count={12}>
                  Cerradas
                </TabsTrigger>
              </TabsList>
              <TabsContent value="uno">
                <p className="text-sm text-muted">Contenido de la primera pestaña.</p>
              </TabsContent>
              <TabsContent value="dos">
                <p className="text-sm text-muted">Contenido de la segunda pestaña.</p>
              </TabsContent>
            </Tabs>
          </Section>
        </div>

        <Section title="Ventanas y confirmaciones" path="components/ui/dialog.tsx, confirm-dialog.tsx">
          <Row>
            <Button variant="secondary" onClick={() => setDialogOpen(true)}>
              Abrir ventana
            </Button>
            <Button variant="secondary" onClick={() => setConfirmOpen(true)}>
              Pedir confirmación
            </Button>
          </Row>
        </Section>

        <div className="grid grid-cols-1 gap-5 xl:grid-cols-3">
          <Section title="Lista vacía" path="components/data/empty-state.tsx">
            <EmptyState title="Todavía no hay registros" description="Crea el primero para empezar." action={<Button size="sm">Nuevo registro</Button>} />
          </Section>
          <Section title="Carga fallida" path="components/data/error-state.tsx">
            <ErrorState message="El servidor tardó demasiado en responder." onRetry={() => toast('Reintentando')} />
          </Section>
          <Section title="Cargando" path="components/ui/skeleton.tsx">
            <div className="space-y-3 py-6">
              <Skeleton className="h-5 w-2/3" />
              <Skeleton className="h-4 w-full" />
              <Skeleton className="h-4 w-5/6" />
              <Skeleton className="h-24 w-full" />
            </div>
          </Section>
        </div>
      </div>

      <Dialog
        open={dialogOpen}
        onOpenChange={setDialogOpen}
        title="Nuevo registro"
        description="Las ventanas se usan para crear o editar sin salir de la pantalla."
        footer={
          <>
            <Button variant="secondary" onClick={() => setDialogOpen(false)}>
              Cancelar
            </Button>
            <Button onClick={() => setDialogOpen(false)}>Guardar</Button>
          </>
        }
      >
        <FormField label="Nombre" className="pb-2">
          <Input />
        </FormField>
      </Dialog>
      <ConfirmDialog
        open={confirmOpen}
        onOpenChange={setConfirmOpen}
        title="Eliminar registro"
        description="El registro se borrará. Esta acción no se puede deshacer."
        confirmLabel="Eliminar"
        destructive
        onConfirm={() => setConfirmOpen(false)}
      />
    </>
  )
}

function Section({ title, path, children }: { title: string; path: string; children: ReactNode }) {
  return (
    <Card>
      <CardHeader title={title} description={path} />
      <div className="space-y-4">{children}</div>
    </Card>
  )
}

function Row({ children }: { children: ReactNode }) {
  return <div className="flex flex-wrap items-center gap-3">{children}</div>
}
