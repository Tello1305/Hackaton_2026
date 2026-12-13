import { APP_NAME } from '@/config/app'
import { cn } from '@/lib/utils'

/** Logotipo: el símbolo y, si cabe, el nombre del sistema (se cambia en config/app.ts). */
export function Logo({ compact, onDark, className }: { compact?: boolean; onDark?: boolean; className?: string }) {
  return (
    <span className={cn('inline-flex items-center gap-2.5', className)}>
      <svg viewBox="0 0 32 32" className="size-8 shrink-0" aria-hidden>
        <circle cx="16" cy="16" r="11" fill="none" stroke="var(--color-brand)" strokeWidth="6" strokeDasharray="8.6 3.4" />
      </svg>
      {!compact && <span className={cn('font-display text-xl font-semibold tracking-tight', onDark ? 'text-white' : 'text-ink')}>{APP_NAME}</span>}
      {compact && <span className="sr-only">{APP_NAME}</span>}
    </span>
  )
}
