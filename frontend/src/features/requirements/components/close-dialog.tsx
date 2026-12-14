import { useState } from 'react'
import { toast } from 'sonner'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Dialog } from '@/components/ui/dialog'
import { FormField } from '@/components/ui/form-field'
import { Textarea } from '@/components/ui/input'
import { errorMessage } from '@/lib/api-error'
import { useRequirementMutations } from '../hooks'
import type { RequirementDetail } from '../types'

interface CloseDialogProps {
  open: boolean
  onOpenChange: (open: boolean) => void
  requirement: RequirementDetail
}

/** Cierre de un requerimiento. Después de cerrarlo ya no admite avances, riesgos ni cambios, y espera la conformidad del cliente. */
export function CloseDialog({ open, onOpenChange, requirement }: CloseDialogProps) {
  const { close } = useRequirementMutations()
  const [note, setNote] = useState('')

  // Al cerrar la ventana se descarta la nota escrita
  const changeOpen = (next: boolean) => {
    if (!next) setNote('')
    onOpenChange(next)
  }

  const openRisks = requirement.risks.filter((risk) => risk.status === 'OPEN').length
  const warnings = [
    requirement.progress < 100 && `El avance registrado es ${requirement.progress}%, no 100%.`,
    openRisks > 0 && `${openRisks === 1 ? 'Queda 1 riesgo abierto' : `Quedan ${openRisks} riesgos abiertos`}.`,
  ].filter(Boolean)

  const confirm = async () => {
    try {
      await close.mutateAsync({ id: requirement.id, note })
      toast.success(`Requerimiento ${requirement.code} cerrado`)
      changeOpen(false)
    } catch (error) {
      toast.error(errorMessage(error))
    }
  }

  return (
    <Dialog
      open={open}
      onOpenChange={changeOpen}
      title={`Cerrar ${requirement.code}`}
      description="Se da por terminado: ya no admite avances, riesgos ni cambios, y queda esperando la conformidad del cliente."
      footer={
        <>
          <Button variant="secondary" onClick={() => changeOpen(false)}>
            Cancelar
          </Button>
          <Button loading={close.isPending} onClick={confirm}>
            Cerrar requerimiento
          </Button>
        </>
      }
    >
      <div className="space-y-4 pb-2">
        {warnings.length > 0 && (
          <Alert tone="warning" title="Antes de cerrar">
            {warnings.join(' ')} Puedes cerrarlo igual; quedará registrado así.
          </Alert>
        )}
        <FormField label="Nota de cierre" hint="Opcional. Por ejemplo, qué se entregó y cómo puede probarlo el cliente.">
          <Textarea rows={3} maxLength={1000} value={note} onChange={(event) => setNote(event.target.value)} />
        </FormField>
      </div>
    </Dialog>
  )
}
