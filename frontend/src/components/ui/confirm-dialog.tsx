import { Button } from './button'
import { Dialog } from './dialog'

interface ConfirmDialogProps {
  open: boolean
  onOpenChange: (open: boolean) => void
  title: string
  description: string
  /** Texto del botón que ejecuta la acción, por ejemplo "Eliminar". */
  confirmLabel: string
  onConfirm: () => void
  loading?: boolean
  /** true cuando la acción no se puede deshacer (botón rojo). */
  destructive?: boolean
}

/** Pide confirmación antes de una acción delicada (eliminar, desactivar...). */
export function ConfirmDialog({ open, onOpenChange, title, description, confirmLabel, onConfirm, loading, destructive }: ConfirmDialogProps) {
  return (
    <Dialog
      open={open}
      onOpenChange={onOpenChange}
      title={title}
      description={description}
      size="sm"
      footer={
        <>
          <Button variant="secondary" onClick={() => onOpenChange(false)}>
            Cancelar
          </Button>
          <Button variant={destructive ? 'danger' : 'primary'} loading={loading} onClick={onConfirm}>
            {confirmLabel}
          </Button>
        </>
      }
    >
      {null}
    </Dialog>
  )
}
