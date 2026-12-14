import { zodResolver } from '@hookform/resolvers/zod'
import { Plus, ShieldCheck, Trash2 } from 'lucide-react'
import { useEffect, useState } from 'react'
import { Controller, useForm } from 'react-hook-form'
import { toast } from 'sonner'
import { z } from 'zod'
import { Button } from '@/components/ui/button'
import { Card, CardHeader } from '@/components/ui/card'
import { ConfirmDialog } from '@/components/ui/confirm-dialog'
import { Dialog } from '@/components/ui/dialog'
import { FormField } from '@/components/ui/form-field'
import { Textarea } from '@/components/ui/input'
import { Select } from '@/components/ui/select'
import { applyFieldErrors, errorMessage } from '@/lib/api-error'
import { formatDate } from '@/lib/format'
import { useRequirementMutations } from '../hooks'
import { RISK_LEVELS, RISK_LEVEL_LABELS, type Risk } from '../types'
import { RiskLevelBadge, RiskStatusBadge } from './badges'

const schema = z.object({
  description: z.string().trim().min(1, 'Describe el riesgo').max(1000, 'Usa 1000 caracteres como máximo'),
  level: z.enum(RISK_LEVELS),
  mitigation: z.string().max(1000, 'Usa 1000 caracteres como máximo'),
})
type FormValues = z.infer<typeof schema>

const levelOptions = RISK_LEVELS.map((level) => ({ value: level, label: RISK_LEVEL_LABELS[level] }))

interface RiskPanelProps {
  requirementId: number
  risks: Risk[]
  /** true si la persona puede registrar y mitigar riesgos (equipo, y el requerimiento sigue abierto). */
  canManage: boolean
  /** true si la persona puede borrar un riesgo registrado por error (gerencia, y el requerimiento sigue abierto). */
  canDelete?: boolean
}

/** Riesgos de un requerimiento. Al resolverse quedan como mitigados; solo la gerencia puede borrar uno registrado por error. */
export function RiskPanel({ requirementId, risks, canManage, canDelete }: RiskPanelProps) {
  const { addRisk, mitigateRisk, removeRisk } = useRequirementMutations()
  const [deleting, setDeleting] = useState<Risk | null>(null)
  const [adding, setAdding] = useState(false)
  const [mitigating, setMitigating] = useState<Risk | null>(null)
  const [mitigation, setMitigation] = useState('')

  const {
    register,
    control,
    handleSubmit,
    reset,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<FormValues>({ resolver: zodResolver(schema) })

  useEffect(() => {
    if (adding) reset({ description: '', level: 'MEDIUM', mitigation: '' })
  }, [adding, reset])

  const submitRisk = handleSubmit(async (values) => {
    try {
      await addRisk.mutateAsync({ id: requirementId, input: values })
      toast.success('Riesgo registrado')
      setAdding(false)
    } catch (error) {
      if (!applyFieldErrors(error, setError)) toast.error(errorMessage(error))
    }
  })

  const confirmMitigation = async () => {
    if (!mitigating) return
    try {
      await mitigateRisk.mutateAsync({ riskId: mitigating.id, mitigation })
      toast.success('Riesgo mitigado')
      setMitigating(null)
    } catch (error) {
      toast.error(errorMessage(error))
    }
  }

  const confirmDelete = async () => {
    if (!deleting) return
    try {
      await removeRisk.mutateAsync(deleting.id)
      toast.success('Riesgo eliminado')
      setDeleting(null)
    } catch (error) {
      toast.error(errorMessage(error))
    }
  }

  const openCount = risks.filter((risk) => risk.status === 'OPEN').length

  return (
    <Card>
      <CardHeader
        title="Riesgos"
        description={risks.length === 0 ? undefined : openCount === 0 ? 'Ninguno abierto' : `${openCount} ${openCount === 1 ? 'abierto' : 'abiertos'}`}
        actions={
          canManage && (
            <Button variant="secondary" size="sm" onClick={() => setAdding(true)}>
              <Plus />
              Registrar riesgo
            </Button>
          )
        }
      />

      {risks.length === 0 ? (
        <p className="text-sm text-muted">No hay riesgos registrados.</p>
      ) : (
        <ul className="divide-y divide-line">
          {risks.map((risk) => (
            <li key={risk.id} className="py-3 first:pt-0 last:pb-0">
              <div className="flex flex-wrap items-center gap-2">
                <RiskStatusBadge status={risk.status} />
                <RiskLevelBadge level={risk.level} />
              </div>
              <p className="mt-2 whitespace-pre-line">{risk.description}</p>
              {risk.mitigation && (
                <p className="mt-1 text-sm whitespace-pre-line text-muted">
                  <span className="font-medium text-ink">{risk.status === 'OPEN' ? 'Plan:' : 'Mitigación:'}</span> {risk.mitigation}
                </p>
              )}
              <p className="mt-1.5 text-xs text-muted">
                {risk.createdBy.name}, {formatDate(risk.createdAt)}
                {risk.mitigatedAt && ` · mitigado el ${formatDate(risk.mitigatedAt)}`}
              </p>
              {((canManage && risk.status === 'OPEN') || canDelete) && (
                <div className="mt-1.5 flex flex-wrap gap-x-5 gap-y-1">
                  {canManage && risk.status === 'OPEN' && (
                    <Button
                      variant="link"
                      size="sm"
                      onClick={() => {
                        setMitigation(risk.mitigation ?? '')
                        setMitigating(risk)
                      }}
                    >
                      <ShieldCheck />
                      Marcar como mitigado
                    </Button>
                  )}
                  {canDelete && (
                    <Button variant="link" size="sm" className="text-danger" onClick={() => setDeleting(risk)}>
                      <Trash2 />
                      Eliminar riesgo
                    </Button>
                  )}
                </div>
              )}
            </li>
          ))}
        </ul>
      )}

      <Dialog
        open={adding}
        onOpenChange={setAdding}
        title="Registrar riesgo"
        description="Algo que puede retrasar o impedir este requerimiento."
        footer={
          <>
            <Button variant="secondary" onClick={() => setAdding(false)}>
              Cancelar
            </Button>
            <Button type="submit" form="risk-form" loading={isSubmitting}>
              Registrar riesgo
            </Button>
          </>
        }
      >
        <form id="risk-form" onSubmit={submitRisk} noValidate className="space-y-4 pb-2">
          <FormField label="Riesgo" error={errors.description?.message}>
            <Textarea rows={3} placeholder="El proveedor aún no entrega el acceso al ambiente de pruebas." {...register('description')} />
          </FormField>
          <Controller
            control={control}
            name="level"
            render={({ field }) => (
              <FormField label="Nivel" error={errors.level?.message}>
                <Select options={levelOptions} value={field.value} onValueChange={field.onChange} />
              </FormField>
            )}
          />
          <FormField label="Plan de mitigación" error={errors.mitigation?.message} hint="Opcional. Qué se hará para que no ocurra.">
            <Textarea rows={3} {...register('mitigation')} />
          </FormField>
        </form>
      </Dialog>

      <Dialog
        open={mitigating !== null}
        onOpenChange={(open) => !open && setMitigating(null)}
        title="Marcar riesgo como mitigado"
        description="El riesgo queda en el historial como resuelto."
        footer={
          <>
            <Button variant="secondary" onClick={() => setMitigating(null)}>
              Cancelar
            </Button>
            <Button loading={mitigateRisk.isPending} onClick={confirmMitigation}>
              Marcar como mitigado
            </Button>
          </>
        }
      >
        <div className="space-y-4 pb-2">
          <p className="text-sm whitespace-pre-line">{mitigating?.description}</p>
          <FormField label="Qué se hizo para resolverlo" hint="Opcional.">
            <Textarea rows={3} maxLength={1000} value={mitigation} onChange={(event) => setMitigation(event.target.value)} />
          </FormField>
        </div>
      </Dialog>

      <ConfirmDialog
        open={deleting !== null}
        onOpenChange={(open) => !open && setDeleting(null)}
        title="Eliminar riesgo"
        description={`Se borrará el riesgo "${deleting?.description ?? ''}". Esta acción no se puede deshacer.`}
        confirmLabel="Eliminar riesgo"
        destructive
        loading={removeRisk.isPending}
        onConfirm={confirmDelete}
      />
    </Card>
  )
}
