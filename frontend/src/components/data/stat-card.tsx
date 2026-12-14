import { ArrowDownRight, ArrowUpRight, Info, type LucideIcon } from 'lucide-react'
import { Tooltip } from '@/components/ui/tooltip'
import { cn } from '@/lib/utils'

const tones = {
  brand: 'bg-brand-soft text-brand-strong',
  info: 'bg-info-soft text-info',
  success: 'bg-success-soft text-success',
  warning: 'bg-warning-soft text-warning',
  violet: 'bg-[#e6e0fa] text-[#5a3fd0]',
}

interface StatCardProps {
  label: string
  /** La cifra principal, ya formateada: "1,022" o "S/ 53,000". */
  value: string
  /** Texto pequeño junto a la cifra: "/ 100" o "h". */
  suffix?: string
  icon: LucideIcon
  tone?: keyof typeof tones
  /** Variación respecto al periodo anterior. */
  delta?: { direction: 'up' | 'down'; text: string; isGood?: boolean }
  /** Una línea de contexto bajo la cifra: "Antes: de 1 a 4 días". */
  note?: string
  /** Explicación de qué mide, al pasar el cursor por el icono de información. */
  hint?: string
}

/**
 * Tarjeta de indicador (KPI): un icono, una etiqueta y una cifra grande.
 *   <StatCard label="Proyectos" value="95" suffix="/ 100" icon={Briefcase}
 *             delta={{ direction: 'up', text: '12 % más que el mes pasado', isGood: true }} />
 */
export function StatCard({ label, value, suffix, icon: Icon, tone = 'brand', delta, note, hint }: StatCardProps) {
  const DeltaIcon = delta?.direction === 'up' ? ArrowUpRight : ArrowDownRight
  return (
    <article className="rounded-card bg-surface p-5">
      <span className={cn('flex size-11 items-center justify-center rounded-full', tones[tone])}>
        <Icon className="size-5" aria-hidden />
      </span>
      <p className="mt-4 flex items-center gap-1.5 text-sm text-muted">
        {label}
        {hint && (
          <Tooltip label={hint}>
            <button type="button" aria-label={`Qué mide: ${hint}`} className="rounded-full text-muted hover:text-ink">
              <Info className="size-3.5" aria-hidden />
            </button>
          </Tooltip>
        )}
      </p>
      <p className="tabular mt-1 font-display text-3xl leading-none font-semibold tracking-tight">
        {value}
        {suffix && <span className="ml-1 font-sans text-sm font-medium tracking-normal text-muted">{suffix}</span>}
      </p>
      {note && <p className="mt-3 text-xs text-muted">{note}</p>}
      {delta && (
        <p className="mt-3 flex items-center gap-1 text-xs text-muted">
          <DeltaIcon className={cn('size-3.5', delta.isGood === false ? 'text-danger' : 'text-success')} aria-hidden />
          {delta.text}
        </p>
      )}
    </article>
  )
}
