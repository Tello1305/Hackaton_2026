import type { ColumnDef } from '@tanstack/react-table'
import { ClipboardList, Plus, SearchX, ShieldAlert } from 'lucide-react'
import { useMemo, useState } from 'react'
import { Link, useSearchParams } from 'react-router'
import { DataTable } from '@/components/data/data-table'
import { EmptyState } from '@/components/data/empty-state'
import { ErrorState } from '@/components/data/error-state'
import { SearchInput } from '@/components/data/search-input'
import { PageHeader } from '@/components/layout/page-header'
import { useAuth } from '@/features/auth/auth-context'
import { Button } from '@/components/ui/button'
import { Card } from '@/components/ui/card'
import { Pagination } from '@/components/ui/pagination'
import { Progress } from '@/components/ui/progress'
import { Select } from '@/components/ui/select'
import { MULTI_PROJECT } from '@/config/app'
import { ALL_PROJECTS, ProjectFilter, projectIdOf } from '@/features/projects/components/project-select'
import { useProjects } from '@/features/projects/hooks'
import { errorMessage } from '@/lib/api-error'
import { formatRelative } from '@/lib/format'
import { PriorityBadge, StatusBadge } from '../components/badges'
import { DateRangeFilter } from '../components/date-range-filter'
import { ExportButton } from '../components/export-button'
import { OverviewStrip } from '../components/overview-strip'
import { RequirementFormDialog } from '../components/requirement-form-dialog'
import { useRequirements } from '../hooks'
import { PRIORITIES, PRIORITY_LABELS, STATUSES, STATUS_LABELS, type DateRange, type Priority, type Requirement, type RequirementStatus } from '../types'

const ALL = 'ALL'
// "Espera conformidad" no es un estado más del backend: son los cerrados que el cliente todavía no ha respondido
const AWAITING = 'AWAITING'
const statusOptions = [
  { value: ALL, label: 'Todos los estados' },
  ...STATUSES.map((status) => ({ value: status, label: STATUS_LABELS[status] })),
  { value: AWAITING, label: 'Espera conformidad' },
]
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
  { id: 'project', header: 'Proyecto', enableSorting: false, cell: ({ row }) => <span className="text-muted">{row.original.project?.name ?? 'Sin proyecto'}</span> },
  { header: 'Prioridad', accessorKey: 'priority', enableSorting: false, cell: ({ row }) => <PriorityBadge priority={row.original.priority} /> },
  { header: 'Estado', accessorKey: 'status', enableSorting: false, cell: ({ row }) => <StatusBadge status={row.original.status} awaitingApproval={row.original.awaitingApproval} approved={row.original.approvedAt !== null} /> },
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
  // Un cliente ve solo los requerimientos que registró; el equipo los ve todos. Lo decide el backend.
  const { hasRole } = useAuth()
  const isClient = hasRole('USER')
  const [searchParams] = useSearchParams()
  const projects = useProjects()
  // Desde la pantalla Proyectos se llega con ?proyecto=ID: la lista arranca filtrada por ese proyecto
  const [project, setProject] = useState(searchParams.get('proyecto') ?? ALL_PROJECTS)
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
      status: status === ALL || status === AWAITING ? undefined : (status as RequirementStatus),
      awaitingApproval: status === AWAITING ? true : undefined,
      priority: priority === ALL ? undefined : (priority as Priority),
      from: dates.from || undefined,
      to: dates.to || undefined,
      projectId: projectIdOf(project),
    }),
    [search, status, priority, dates, project],
  )
  // La columna Proyecto solo aporta algo si la persona ve más de uno y no ha filtrado por uno
  const showProject = MULTI_PROJECT && (projects.data?.length ?? 0) > 1 && project === ALL_PROJECTS
  const visibleColumns = useMemo(() => (showProject ? columns : columns.filter((column) => column.id !== 'project')), [showProject])
  const activeProjects = projects.data?.filter((item) => item.status === 'ACTIVE') ?? []
  const canCreate = activeProjects.length > 0
  const requirements = useRequirements({ ...filters, page, size: 10 })

  const hasFilters = search !== '' || status !== ALL || priority !== ALL || dates.from !== '' || dates.to !== '' || project !== ALL_PROJECTS
  const clearFilters = () => {
    setSearch('')
    setStatus(ALL)
    setPriority(ALL)
    setDates({ from: '', to: '' })
    setProject(ALL_PROJECTS)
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
        title={isClient ? 'Mis requerimientos' : 'Requerimientos'}
        description={
          isClient
            ? 'Lo que pediste y cómo va cada pedido, con sus avances, riesgos y cierre.'
            : 'Lo que pidió el cliente y cómo va cada pedido, con sus avances, riesgos y cierre.'
        }
        actions={
          <>
            <ExportButton filters={filters} />
            <Button onClick={() => setFormOpen(true)} disabled={!canCreate}>
              <Plus />
              Nuevo requerimiento
            </Button>
          </>
        }
      />

      <OverviewStrip
        ownOnly={isClient}
        projectId={projectIdOf(project)}
        onShowAwaiting={() => {
          setStatus(AWAITING)
          setPage(0)
        }}
      />

      <Card>
        <div className="mb-4 flex flex-wrap items-center gap-3">
          <ProjectFilter value={project} onChange={filterBy(setProject)} />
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
              columns={visibleColumns}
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
                ) : projects.data?.length === 0 ? (
                  <EmptyState
                    icon={ClipboardList}
                    title={MULTI_PROJECT ? 'Todavía no participas en ningún proyecto' : 'Tu cuenta todavía no tiene acceso'}
                    description={
                      MULTI_PROJECT
                        ? 'Los requerimientos se registran dentro de un proyecto. Pide a la gerencia que te añada al tuyo, o crea uno en la pantalla Proyectos si eres de la gerencia.'
                        : 'Pide a la gerencia que te dé acceso para ver y registrar requerimientos.'
                    }
                  />
                ) : (
                  <EmptyState
                    icon={ClipboardList}
                    title="Todavía no hay requerimientos"
                    description="Registra el primero: aquí se verá su avance, sus riesgos y su cierre."
                    action={canCreate ? <Button onClick={() => setFormOpen(true)}>Nuevo requerimiento</Button> : undefined}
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

      <RequirementFormDialog
        open={formOpen}
        onOpenChange={setFormOpen}
        defaultProjectId={projectIdOf(project)}
        // Recién creado todavía no tiene avances que ver: se queda en la lista, donde aparece el primero
        onCreated={() => {
          setPage(0)
        }}
      />
    </>
  )
}
