import { CalendarSearch } from 'lucide-react'
import { useState } from 'react'
import { EmptyState } from '@/components/data/empty-state'
import { ErrorState } from '@/components/data/error-state'
import { PageHeader } from '@/components/layout/page-header'
import { useAuth } from '@/features/auth/auth-context'
import { Button } from '@/components/ui/button'
import { Card } from '@/components/ui/card'
import { Pagination } from '@/components/ui/pagination'
import { Skeleton } from '@/components/ui/skeleton'
import { ALL_PROJECTS, ProjectFilter, projectIdOf } from '@/features/projects/components/project-select'
import { errorMessage } from '@/lib/api-error'
import { DateRangeFilter, datePresets } from '../components/date-range-filter'
import { ExportButton } from '../components/export-button'
import { UpdateTimeline } from '../components/update-timeline'
import { useProgressFeed } from '../hooks'
import type { DateRange } from '../types'

const presets = [
  { label: 'Hoy', range: datePresets.today },
  { label: 'Últimos 7 días', range: datePresets.last7Days },
  { label: 'Este mes', range: datePresets.thisMonth },
]

/** Seguimiento: todos los avances registrados en un rango de fechas, de cualquier requerimiento. */
export function TrackingPage() {
  const { hasRole } = useAuth()
  const [dates, setDates] = useState<DateRange>(datePresets.last7Days)
  const [project, setProject] = useState(ALL_PROJECTS)
  const [page, setPage] = useState(0)

  const range = { from: dates.from || undefined, to: dates.to || undefined, projectId: projectIdOf(project) }
  const feed = useProgressFeed({ ...range, page, size: 10 })

  const changeDates = (next: DateRange) => {
    setDates(next)
    setPage(0)
  }

  return (
    <>
      <PageHeader
        title="Seguimiento"
        description={
          hasRole('USER')
            ? 'Los avances de tus requerimientos en las fechas que elijas, con sus evidencias.'
            : 'Los avances registrados en las fechas que elijas, con sus evidencias. Es el reporte que antes se armaba a mano.'
        }
        actions={<ExportButton filters={range} />}
      />

      <Card>
        <div className="mb-6 flex flex-wrap items-center gap-3">
          <ProjectFilter
            value={project}
            onChange={(value) => {
              setProject(value)
              setPage(0)
            }}
          />
          <DateRangeFilter value={dates} onChange={changeDates} />
          <div className="flex flex-wrap gap-2">
            {presets.map((preset) => {
              const target = preset.range()
              const active = target.from === dates.from && target.to === dates.to
              return (
                <Button key={preset.label} variant={active ? 'primary' : 'secondary'} size="sm" aria-pressed={active} onClick={() => changeDates(target)}>
                  {preset.label}
                </Button>
              )
            })}
          </div>
        </div>

        {feed.isError ? (
          <ErrorState message={errorMessage(feed.error)} onRetry={() => feed.refetch()} />
        ) : feed.isPending ? (
          <div className="space-y-4" aria-busy="true" aria-label="Cargando avances">
            <Skeleton className="h-20 w-full" />
            <Skeleton className="h-20 w-full" />
          </div>
        ) : feed.data.content.length === 0 ? (
          <EmptyState icon={CalendarSearch} title="No hay avances en esas fechas" description="Prueba con un rango más amplio." />
        ) : (
          <>
            <UpdateTimeline updates={feed.data.content} showRequirement />
            <Pagination page={feed.data.page.number} totalPages={feed.data.page.totalPages} totalElements={feed.data.page.totalElements} onPageChange={setPage} />
          </>
        )}
      </Card>
    </>
  )
}
