import type { ColumnDef } from '@tanstack/react-table'
import { useMemo, useState } from 'react'
import { DataTable } from '@/components/data/data-table'
import { EmptyState } from '@/components/data/empty-state'
import { ProgressRing } from '@/components/data/progress-ring'
import { Badge } from '@/components/ui/badge'
import { Card, CardHeader } from '@/components/ui/card'
import { Select } from '@/components/ui/select'
import { formatDate } from '@/lib/format'
import { PROJECT_STATUS, projects, type Project, type ProjectStatus } from '../data/demo-data'

const ALL = 'ALL'
const managerOptions = [{ value: ALL, label: 'Responsable' }, ...[...new Set(projects.map((project) => project.manager))].map((manager) => ({ value: manager, label: manager }))]
const statusOptions = [{ value: ALL, label: 'Estado' }, ...Object.entries(PROJECT_STATUS).map(([value, { label }]) => ({ value, label }))]

const columns: ColumnDef<Project>[] = [
  { header: 'Nombre', accessorKey: 'name', cell: ({ row }) => <span className="font-medium">{row.original.name}</span> },
  { header: 'Responsable', accessorKey: 'manager' },
  { header: 'Fecha límite', accessorKey: 'dueDate', cell: ({ row }) => formatDate(row.original.dueDate) },
  {
    header: 'Estado',
    accessorKey: 'status',
    cell: ({ row }) => {
      const status = PROJECT_STATUS[row.original.status]
      return <Badge tone={status.tone}>{status.label}</Badge>
    },
  },
  {
    header: 'Avance',
    accessorKey: 'progress',
    meta: { align: 'right' },
    cell: ({ row }) => <ProgressRing value={row.original.progress} tone={PROJECT_STATUS[row.original.status].ring} />,
  },
]

/** Tabla de proyectos con filtros por responsable y estado. */
export function ProjectSummary() {
  const [manager, setManager] = useState(ALL)
  const [status, setStatus] = useState(ALL)

  const rows = useMemo(
    () => projects.filter((project) => (manager === ALL || project.manager === manager) && (status === ALL || project.status === (status as ProjectStatus))),
    [manager, status],
  )

  return (
    <Card>
      <CardHeader
        title="Resumen de proyectos"
        actions={
          <>
            <Select appearance="pill" aria-label="Filtrar por responsable" options={managerOptions} value={manager} onValueChange={setManager} />
            <Select appearance="pill" aria-label="Filtrar por estado" options={statusOptions} value={status} onValueChange={setStatus} />
          </>
        }
      />
      <DataTable
        caption="Resumen de proyectos"
        columns={columns}
        data={rows}
        empty={<EmptyState title="Ningún proyecto coincide con los filtros" description="Cambia el responsable o el estado para ver más." />}
      />
    </Card>
  )
}
