import { useState } from 'react'
import { toast } from 'sonner'
import { Button } from '@/components/ui/button'
import { Dialog } from '@/components/ui/dialog'
import { FormField } from '@/components/ui/form-field'
import { Textarea } from '@/components/ui/input'
import { errorMessage } from '@/lib/api-error'
import { useRequirementMutations } from '../hooks'
import type { RequirementDetail } from '../types'

interface ReviewDialogProps {
  /** Qué va a hacer el cliente: dar su conformidad o devolver el requerimiento. null = ventana cerrada. */
  mode: 'approve' | 'return' | null
  onClose: () => void
  requirement: RequirementDetail
}

/**
 * Respuesta del cliente a un requerimiento que el equipo dio por terminado.
 * La conformidad admite un comentario opcional; la devolución exige el motivo, porque el equipo necesita saber qué corregir.
 */
export function ReviewDialog({ mode, onClose, requirement }: ReviewDialogProps) {
  const { approve, returnToTeam } = useRequirementMutations()
  const [text, setText] = useState('')
  const [error, setError] = useState('')
  const returning = mode === 'return'

  const close = () => {
    setText('')
    setError('')
    onClose()
  }

  const confirm = async () => {
    if (returning && !text.trim()) {
      setError('Explica qué falta o qué hay que corregir')
      return
    }
    try {
      if (returning) {
        await returnToTeam.mutateAsync({ id: requirement.id, reason: text })
        toast.success(`${requirement.code} devuelto al equipo`)
      } else {
        await approve.mutateAsync({ id: requirement.id, comment: text })
        toast.success(`Conformidad registrada para ${requirement.code}`)
      }
      close()
    } catch (failure) {
      toast.error(errorMessage(failure))
    }
  }

  return (
    <Dialog
      open={mode !== null}
      onOpenChange={(open) => !open && close()}
      title={returning ? `Devolver ${requirement.code} al equipo` : `Dar conformidad a ${requirement.code}`}
      description={
        returning
          ? 'El requerimiento vuelve a estar en progreso y el equipo verá tu motivo.'
          : 'Confirmas que lo entregado cumple lo que pediste. Queda registrado con tu nombre y la fecha, y ya no se puede cambiar.'
      }
      footer={
        <>
          <Button variant="secondary" onClick={close}>
            Cancelar
          </Button>
          <Button loading={approve.isPending || returnToTeam.isPending} onClick={confirm}>
            {returning ? 'Devolver al equipo' : 'Dar conformidad'}
          </Button>
        </>
      }
    >
      <div className="pb-2">
        <FormField
          label={returning ? 'Qué falta o qué hay que corregir' : 'Comentario'}
          hint={returning ? undefined : 'Opcional.'}
          error={error || undefined}
        >
          <Textarea
            rows={4}
            maxLength={1000}
            value={text}
            placeholder={returning ? 'El total del reporte no coincide con el de caja.' : undefined}
            onChange={(event) => {
              setText(event.target.value)
              setError('')
            }}
          />
        </FormField>
      </div>
    </Dialog>
  )
}
