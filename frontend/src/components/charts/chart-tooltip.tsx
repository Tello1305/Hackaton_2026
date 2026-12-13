import { formatNumber } from '@/lib/format'

interface TooltipEntry {
  name?: string | number
  value?: number | string
  color?: string
  payload?: { fill?: string }
}

interface ChartTooltipProps {
  active?: boolean
  label?: string | number
  payload?: readonly TooltipEntry[]
  /** Formatea el valor: (v) => formatCurrency(v) */
  valueFormatter?: (value: number) => string
}

/** Cuadro que aparece al pasar el cursor sobre un gráfico. Lo usan todos los gráficos del sistema. */
export function ChartTooltip({ active, label, payload, valueFormatter = formatNumber }: ChartTooltipProps) {
  if (!active || !payload?.length) return null
  return (
    <div className="rounded-control bg-raised px-3 py-2 text-xs shadow-pop ring-1 ring-line">
      {label !== undefined && label !== '' && <p className="mb-1 font-semibold">{label}</p>}
      <ul className="space-y-1">
        {payload.map((entry, index) => (
          <li key={index} className="flex items-center gap-2">
            <span className="size-2 rounded-full" style={{ background: entry.color ?? entry.payload?.fill }} aria-hidden />
            <span className="text-muted">{entry.name}</span>
            <span className="tabular ml-auto pl-3 font-semibold">{typeof entry.value === 'number' ? valueFormatter(entry.value) : entry.value}</span>
          </li>
        ))}
      </ul>
    </div>
  )
}
