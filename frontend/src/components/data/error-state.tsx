import { RotateCw, TriangleAlert } from 'lucide-react'
import { Button } from '@/components/ui/button'

/** Lo que se muestra cuando una carga falla: dice qué pasó y permite reintentar. */
export function ErrorState({ message, onRetry }: { message: string; onRetry?: () => void }) {
  return (
    <div role="alert" className="flex flex-col items-center px-6 py-12 text-center">
      <span className="flex size-12 items-center justify-center rounded-full bg-danger-soft text-danger">
        <TriangleAlert className="size-5" aria-hidden />
      </span>
      <p className="mt-4 font-medium">No se pudo cargar la información</p>
      <p className="mt-1 max-w-sm text-sm text-muted">{message}</p>
      {onRetry && (
        <Button variant="secondary" className="mt-5" onClick={onRetry}>
          <RotateCw />
          Reintentar
        </Button>
      )}
    </div>
  )
}
