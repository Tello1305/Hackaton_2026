import { cn } from '@/lib/utils'

/** Barra de progreso horizontal: <Progress value={72} label="Avance" /> */
export function Progress({ value, label, className }: { value: number; label: string; className?: string }) {
  const clamped = Math.min(100, Math.max(0, value))
  return (
    <div role="progressbar" aria-label={label} aria-valuenow={clamped} aria-valuemin={0} aria-valuemax={100} className={cn('h-2 overflow-hidden rounded-full bg-sunken', className)}>
      <div className="h-full rounded-full bg-brand transition-[width]" style={{ width: `${clamped}%` }} />
    </div>
  )
}
