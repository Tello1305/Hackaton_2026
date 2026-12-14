import { Sparkles } from 'lucide-react'
import { useState } from 'react'
import { useNavigate } from 'react-router'
import { toast } from 'sonner'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Dialog } from '@/components/ui/dialog'
import { FormField } from '@/components/ui/form-field'
import { Input } from '@/components/ui/input'
import { Select } from '@/components/ui/select'
import { Skeleton } from '@/components/ui/skeleton'
import { MULTI_PROJECT } from '@/config/app'
import { useProjects } from '@/features/projects/hooks'
import { DateRangeFilter } from '@/features/requirements/components/date-range-filter'
import type { DateRange } from '@/features/requirements/types'
import { errorMessage } from '@/lib/api-error'
import { count, formatPeriod } from '../format'
import { useReportMutations, useReportPreview } from '../hooks'

type Mode = 'sinceLast' | 'dates'

interface GenerateReportDialogProps {
  open: boolean
  onOpenChange: (open: boolean) => void
  /** Proyecto que aparece ya elegido (por ejemplo, el del filtro de la lista). */
  defaultProjectId?: number
}

/**
 * Ventana para generar un reporte. Antes de confirmar muestra qué periodo cubrirá y cuánta actividad hay.
 * Por defecto continúa donde terminó el reporte anterior.
 */
export function GenerateReportDialog({ open, onOpenChange, defaultProjectId }: GenerateReportDialogProps) {
  const navigate = useNavigate()
  const { generate } = useReportMutations()
  const projects = useProjects()
  // Lo elegido a mano en esta ventana; si no se ha tocado, vale el proyecto por defecto o el único que hay
  const [chosenProject, setChosenProject] = useState<string>()
  // Con un solo proyecto no se pregunta: el reporte es del único que hay (o del primero, si el modo de varios proyectos está oculto)
  const onlyProjectId = projects.data?.length === 1 || (!MULTI_PROJECT && (projects.data?.length ?? 0) > 0) ? projects.data?.[0].id : undefined
  const projectId = chosenProject ? Number(chosenProject) : (defaultProjectId ?? onlyProjectId)
  const [name, setName] = useState('')
  const [mode, setMode] = useState<Mode>('sinceLast')
  const [dates, setDates] = useState<DateRange>({ from: '', to: '' })

  const range = mode === 'dates' ? { from: dates.from || undefined, to: dates.to || undefined } : {}
  const datesMissing = mode === 'dates' && !dates.from && !dates.to
  const preview = useReportPreview({ projectId, ...range }, open && !datesMissing)

  // Al cerrar la ventana se descarta lo escrito
  const changeOpen = (next: boolean) => {
    if (!next) {
      setChosenProject(undefined)
      setName('')
      setMode('sinceLast')
      setDates({ from: '', to: '' })
    }
    onOpenChange(next)
  }

  const submit = async () => {
    if (projectId === undefined) return
    try {
      const report = await generate.mutateAsync({ projectId, name: name.trim() || undefined, ...range })
      toast.success(report.aiGenerated ? 'Reporte generado, con el resumen redactado por la IA' : 'Reporte generado con el resumen automático')
      changeOpen(false)
      navigate(`/reportes/${report.id}`)
    } catch (error) {
      toast.error(errorMessage(error))
    }
  }

  const stats = preview.data?.stats
  const canGenerate = projectId !== undefined && !datesMissing && preview.data?.hasActivity === true

  return (
    <Dialog
      open={open}
      onOpenChange={changeOpen}
      title="Generar reporte"
      description="Reúne todo lo avanzado en el periodo y redacta un resumen para el cliente."
      footer={
        <>
          <Button variant="secondary" onClick={() => changeOpen(false)} disabled={generate.isPending}>
            Cancelar
          </Button>
          <Button loading={generate.isPending} disabled={!canGenerate} onClick={submit}>
            {!generate.isPending && <Sparkles />}
            {generate.isPending ? 'Redactando el reporte' : 'Generar reporte'}
          </Button>
        </>
      }
    >
      <div className="space-y-5 pb-2">
        {MULTI_PROJECT && (projects.data?.length ?? 0) > 1 && (
          <FormField label="Proyecto">
            <Select
              options={(projects.data ?? []).map((project) => ({ value: String(project.id), label: project.name }))}
              value={projectId === undefined ? undefined : String(projectId)}
              onValueChange={setChosenProject}
              placeholder="Elige un proyecto"
            />
          </FormField>
        )}
        <FormField label="Nombre" hint="Opcional. Por ejemplo, el despliegue al que corresponde.">
          <Input value={name} maxLength={150} onChange={(event) => setName(event.target.value)} placeholder="Despliegue 1.4" autoComplete="off" />
        </FormField>

        <fieldset>
          <legend className="text-sm font-medium">Periodo</legend>
          <div className="mt-2 space-y-2">
            <label className="flex items-start gap-3 rounded-control bg-canvas px-4 py-3">
              <input type="radio" name="report-period" checked={mode === 'sinceLast'} onChange={() => setMode('sinceLast')} className="mt-1 accent-brand-strong" />
              <span>
                <span className="block text-sm font-medium">Desde el último reporte</span>
                <span className="block text-sm text-muted">Continúa donde terminó el anterior: nada queda fuera ni se repite.</span>
              </span>
            </label>
            <div className="rounded-control bg-canvas px-4 py-3">
              <label className="flex items-start gap-3">
                <input type="radio" name="report-period" checked={mode === 'dates'} onChange={() => setMode('dates')} className="mt-1 accent-brand-strong" />
                <span className="block text-sm font-medium">Elegir fechas</span>
              </label>
              {mode === 'dates' && (
                <div className="mt-3 pl-7">
                  <DateRangeFilter value={dates} onChange={setDates} />
                </div>
              )}
            </div>
          </div>
        </fieldset>

        <div aria-live="polite">
          {projectId === undefined ? (
            <p className="text-sm text-muted">{MULTI_PROJECT ? 'Elige el proyecto del que quieres el reporte.' : 'Tu cuenta todavía no tiene acceso para generar reportes.'}</p>
          ) : datesMissing ? (
            <p className="text-sm text-muted">Elige al menos una fecha.</p>
          ) : preview.isPending ? (
            <Skeleton className="h-16 w-full" />
          ) : preview.isError ? (
            <Alert tone="danger">{errorMessage(preview.error)}</Alert>
          ) : stats && preview.data.hasActivity ? (
            <div className="rounded-control bg-brand-soft px-4 py-3 text-sm">
              <p className="font-medium">{formatPeriod(preview.data.periodStart, preview.data.periodEnd)}</p>
              <p className="mt-1">
                {count(stats.updates, 'avance', 'avances')} en {count(stats.requirementsWithProgress, 'requerimiento', 'requerimientos')},{' '}
                {count(stats.closed, 'cierre', 'cierres')}, {count(stats.created, 'requerimiento nuevo', 'requerimientos nuevos')} y{' '}
                {count(stats.openRisks, 'riesgo abierto', 'riesgos abiertos')}.
              </p>
            </div>
          ) : (
            <Alert tone="info">{mode === 'sinceLast' ? 'No hay actividad nueva desde el último reporte.' : 'No hay actividad en esas fechas.'}</Alert>
          )}
        </div>

        {preview.data && !preview.data.aiAvailable && (
          <Alert tone="warning" title="La IA no está configurada">
            El reporte se generará con un resumen automático. Para que lo redacte la IA, define ANTHROPIC_API_KEY en backend/.env y reinicia el backend.
          </Alert>
        )}
      </div>
    </Dialog>
  )
}
