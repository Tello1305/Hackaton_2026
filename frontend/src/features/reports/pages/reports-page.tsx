import type { ColumnDef } from '@tanstack/react-table'
import { FileText, Sparkles } from 'lucide-react'
import { useState } from 'react'
import { Link } from 'react-router'
import { DataTable } from '@/components/data/data-table'
import { EmptyState } from '@/components/data/empty-state'
import { ErrorState } from '@/components/data/error-state'
import { PageHeader } from '@/components/layout/page-header'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card } from '@/components/ui/card'
import { Pagination } from '@/components/ui/pagination'
import { useAuth } from '@/features/auth/auth-context'
import { errorMessage } from '@/lib/api-error'
import { formatRelative } from '@/lib/format'
import { GenerateReportDialog } from '../components/generate-report-dialog'
import { formatPeriod } from '../format'
import { useReports } from '../hooks'
import type { ReportSummary } from '../types'

const columns: ColumnDef<ReportSummary>[] = [
  {
    header: 'Reporte',
    accessorKey: 'name',
    enableSorting: false,
    cell: ({ row }) => (
      <Link to={`/reportes/${row.original.id}`} className="group block min-w-64">
        <span className="block font-medium group-hover:text-brand-strong group-hover:underline">{row.original.name}</span>
        <span className="block text-sm text-muted">{formatPeriod(row.original.periodStart, row.original.periodEnd)}</span>
      </Link>
    ),
  },
  { header: 'Avances', accessorKey: 'updatesCount', enableSorting: false, cell: ({ row }) => <span className="tabular">{row.original.updatesCount}</span> },
  { header: 'Cerrados', accessorKey: 'closedCount', enableSorting: false, cell: ({ row }) => <span className="tabular">{row.original.closedCount}</span> },
  { header: 'Riesgos abiertos', accessorKey: 'openRisksCount', enableSorting: false, cell: ({ row }) => <span className="tabular">{row.original.openRisksCount}</span> },
  {
    header: 'Resumen',
    accessorKey: 'aiGenerated',
    enableSorting: false,
    cell: ({ row }) =>
      row.original.aiGenerated ? (
        <Badge tone="brand">
          <Sparkles aria-hidden />
          Redactado con IA
        </Badge>
      ) : (
        <Badge tone="neutral">Automático</Badge>
      ),
  },
  {
    header: 'Generado',
    accessorKey: 'createdAt',
    enableSorting: false,
    cell: ({ row }) => (
      <span className="text-muted">
        {row.original.createdBy.name}, {formatRelative(row.original.createdAt)}
      </span>
    ),
  },
]

/** Reportes de avance generados, del más reciente al más antiguo. El equipo los genera; el cliente los consulta. */
export function ReportsPage() {
  const { hasRole } = useAuth()
  // Solo el equipo genera reportes (el backend también lo valida)
  const canGenerate = hasRole('ADMIN', 'SUPERVISOR')
  const [page, setPage] = useState(0)
  const [generating, setGenerating] = useState(false)
  const reports = useReports({ page, size: 10 })

  const generateButton = (
    <Button onClick={() => setGenerating(true)}>
      <Sparkles />
      Generar reporte
    </Button>
  )

  return (
    <>
      <PageHeader
        title="Reportes"
        description="El reporte de avance de cada despliegue, listo en segundos: todo lo avanzado en el periodo y un resumen para el cliente."
        actions={canGenerate ? generateButton : undefined}
      />

      <Card>
        {reports.isError ? (
          <ErrorState message={errorMessage(reports.error)} onRetry={() => reports.refetch()} />
        ) : (
          <>
            <DataTable
              caption="Reportes de avance"
              columns={columns}
              data={reports.data?.content ?? []}
              loading={reports.isPending}
              empty={
                <EmptyState
                  icon={FileText}
                  title="Todavía no hay reportes"
                  description={
                    canGenerate
                      ? 'Genera el primero después de un despliegue: reúne los avances desde el inicio y redacta el resumen.'
                      : 'Cuando el equipo genere un reporte de avance, aparecerá aquí.'
                  }
                  action={canGenerate ? generateButton : undefined}
                />
              }
            />
            {reports.data && (
              <Pagination page={reports.data.page.number} totalPages={reports.data.page.totalPages} totalElements={reports.data.page.totalElements} onPageChange={setPage} />
            )}
          </>
        )}
      </Card>

      <GenerateReportDialog open={generating} onOpenChange={setGenerating} />
    </>
  )
}
