import { LoaderCircle } from 'lucide-react'
import { cn } from '@/lib/utils'

/** Indicador de carga. Con fullScreen ocupa toda la pantalla (arranque de la app). */
export function Spinner({ label = 'Cargando', fullScreen, className }: { label?: string; fullScreen?: boolean; className?: string }) {
  const icon = <LoaderCircle className={cn('size-5 animate-spin text-brand', className)} aria-hidden />
  if (!fullScreen) {
    return (
      <span role="status" className="inline-flex items-center gap-2 text-sm text-muted">
        {icon}
        {label}
      </span>
    )
  }
  return (
    <div role="status" className="flex min-h-dvh items-center justify-center gap-3 bg-canvas text-muted">
      {icon}
      {label}
    </div>
  )
}
