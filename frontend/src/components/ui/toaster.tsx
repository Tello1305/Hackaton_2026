import { Toaster as SonnerToaster } from 'sonner'

/**
 * Avisos breves que aparecen en una esquina. Se lanzan desde cualquier parte con:
 *   import { toast } from 'sonner'
 *   toast.success('Guardado')   /   toast.error('No se pudo guardar')
 */
export function Toaster() {
  return (
    <SonnerToaster
      position="bottom-right"
      toastOptions={{
        classNames: {
          toast: '!rounded-control !border-line !bg-raised !text-ink !shadow-pop !font-sans',
          description: '!text-muted',
        },
      }}
    />
  )
}
