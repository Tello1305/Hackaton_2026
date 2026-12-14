import type { ColumnDef } from '@tanstack/react-table'
import { ClipboardList, Plus, SearchX, ShieldAlert } from 'lucide-react'
import { useMemo, useState } from 'react'
import { Link, useNavigate } from 'react-router'
import { DataTable } from '@/components/data/data-table'
import { EmptyState } from '@/components/data/empty-state'
import { ErrorState } from '@/components/data/error-state'
import { SearchInput } from '@/components/data/search-input'
import { PageHeader } from '@/components/layout/page-header'
import { Button } from '@/components/ui/button'
import { Card } from '@/components/ui/card'
import { Pagination } from '@/components/ui/pagination'
import { Progress } from '@/components/ui/progress'
import { Select } from '@/components/ui/select'
import { errorMessage } from '@/lib/api-error'
import { formatRelative } from '@/lib/format'
import { PriorityBadge, StatusBadge } from '../components/badges'
import { DateRangeFilter } from '../components/date-range-filter'
import { ExportButton } from '../components/export-button'
import { RequirementFormDialog } from '../components/requirement-form-dialog'
import { useRequirements } from '../hooks'
import { PRIORITIES, PRIORITY_LABELS, STATUSES, STATUS_LABELS, type DateRange, type Priority, type Requirement, type RequirementStatus } from '../types'

const ALL = 'ALL'
const statusOptions = [{ value: ALL, label: 'Todos los estados' }, ...STATUSES.map((status) => ({ value: status, label: STATUS_LABELS[status] }))]
const priorityOptions = [{ value: ALL, label: 'Todas las prioridades' }, ...PRIORITIES.map((priority) => ({ value: priority, label: `Prioridad ${PRIORITY_LABELS[priority].toLowerCase()}` }))]

const columns: ColumnDef<Requirement>[] = [
  {
    header: 'Requerimiento',
    accessorKey: 'title',
    cell: ({ row }) => (
      <Link to={`/requerimientos/${row.original.id}`} className="group block max-w-md min-w-56">
        <span className="tabular text-xs text-muted">{row.original.code}</span>
        <span className="block truncate font-medium group-hover:text-brand-strong group-hover:underline">{row.original.title}</span>
      </Link>
    ),
  },
  { header: 'Prioridad', accessorKey: 'priority', enableSorting: false, cell: ({ row }) => <PriorityBadge priority={row.original.priority} /> },
  { header: 'Estado', accessorKey: 'status', enableSorting: false, cell: ({ row }) => <StatusBadge status={row.original.status} /> },
  {
    header: 'Avance',
    accessorKey: 'progress',
    cell: ({ row }) => (
      <div className="flex items-center gap-3">
        <Progress value={row.original.progress} label={`Avance de ${row.original.code}`} className="w-28" />
        <span className="tabular w-10 font-medium">{row.original.progress}%</span>
      </div>
    ),
  },
  {
    header: 'Riesgos abiertos',
    accessorKey: 'openRisks',
    cell: ({ row }) =>
      row.original.openRisks > 0 ? (
        <span className="inline-flex items-center gap-1.5 font-medium text-warning">
          <ShieldAlert className="size-4" aria-hidden />
          {row.original.openRisks}
        </span>
      ) : (
        <span className="text-muted">Ninguno</span>
      ),
  },
  { header: 'Última actividad', accessorKey: 'updatedAt', cell: ({ row }) => <span className="text-muted">{formatRelative(row.original.updatedAt)}</span> },
]

/** Lista de requerimientos con búsqueda, filtros por estado, prioridad y fechas, y exportación a Excel. */
export function RequirementsPage() {
  const navigate = useNavigate()
  const [search, setSearch] = useState('')
  const [status, setStatus] = useState(ALL)
  const [priority, setPriority] = useState(ALL)
  const [dates, setDates] = useState<DateRange>({ from: '', to: '' })
  const [page, setPage] = useState(0)
  const [formOpen, setFormOpen] = useState(false)

  // Los mismos filtros sirven para la lista y para el Excel
  const filters = useMemo(
    () => ({
      search: search.trim() || undefined,
      status: status === ALL ? undefined : (status as RequirementStatus),
      priority: priority === ALL ? undefined : (priority as Priority),
      from: dates.from || undefined,
      to: dates.to || undefined,
    }),
    [search, status, priority, dates],
  )
  const requirements = useRequirements({ ...filters, page, size: 10 })

  const hasFilters = search !== '' || status !== ALL || priority !== ALL || dates.from !== '' || dates.to !== ''
  const clearFilters = () => {
    setSearch('')
    setStatus(ALL)
    setPriority(ALL)
    setDates({ from: '', to: '' })
    setPage(0)
  }
  // Al cambiar un filtro se vuelve a la primera página
  const filterBy = <T,>(setter: (value: T) => void) => (value: T) => {
    setter(value)
    setPage(0)
  }

  return (
    <>
      <PageHeader
        title="Requerimientos"
        description="Lo que pidió el cliente y cómo va cada pedido, con sus avances, riesgos y cierre."
        actions={
          <>
            <ExportButton filters={filters} />
            <Button onClick={() => setFormOpen(true)}>
              <Plus />
              Nuevo requerimiento
            </Button>
          </>
        }
      />

      <Card>
        <div className="mb-4 flex flex-wrap items-center gap-3">
          <SearchInput value={search} onChange={filterBy(setSearch)} placeholder="Buscar por título o código" label="Buscar requerimientos" className="w-full sm:w-72" />
          <Select appearance="pill" aria-label="Filtrar por estado" options={statusOptions} value={status} onValueChange={filterBy(setStatus)} className="w-44" />
          <Select appearance="pill" aria-label="Filtrar por prioridad" options={priorityOptions} value={priority} onValueChange={filterBy(setPriority)} className="w-52" />
          <DateRangeFilter value={dates} onChange={filterBy(setDates)} />
          {hasFilters && (
            <Button variant="link" size="sm" onClick={clearFilters}>
              Quitar filtros
            </Button>
          )}
        </div>
        {(dates.from || dates.to) && <p className="mb-3 text-sm text-muted">Con fechas, se muestran los requerimientos registrados o con algún avance en esos días.</p>}

        {requirements.isError ? (
          <ErrorState message={errorMessage(requirements.error)} onRetry={() => requirements.refetch()} />
        ) : (
          <>
            <DataTable
              caption="Requerimientos"
              columns={columns}
              data={requirements.data?.content ?? []}
              loading={requirements.isPending}
              empty={
                hasFilters ? (
                  <EmptyState
                    icon={SearchX}
                    title="Ningún requerimiento coincide con los filtros"
                    description="Prueba con otro texto, otro estado u otras fechas."
                    action={
                      <Button variant="secondary" onClick={clearFilters}>
                        Quitar filtros
                      </Button>
                    }
                  />
                ) : (
                  <EmptyState
                    icon={ClipboardList}
                    title="Todavía no hay requerimientos"
                    description="Registra el primero: aquí se verá su avance, sus riesgos y su cierre."
                    action={<Button onClick={() => setFormOpen(true)}>Nuevo requerimiento</Button>}
                  />
                )
              }
            />
            {requirements.data && (
              <Pagination
                page={requirements.data.page.number}
                totalPages={requirements.data.page.totalPages}
                totalElements={requirements.data.page.totalElements}
                onPageChange={setPage}
              />
            )}
          </>
        )}
      </Card>

      <RequirementFormDialog open={formOpen} onOpenChange={setFormOpen} onCreated={(created) => navigate(`/requerimientos/${created.id}`)} />
    </>
  )
}
