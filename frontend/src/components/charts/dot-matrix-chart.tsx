import { cn } from '@/lib/utils'

interface DotMatrixChartProps {
  /** Una columna por elemento: su nombre y cuántas unidades tiene. */
  data: { label: string; value: number }[]
  /** Qué se cuenta, en singular y plural, para el texto de ayuda: ["proyecto", "proyectos"]. */
  unit: [singular: string, plural: string]
}

/**
 * Columnas de círculos: cada círculo es una unidad y el de arriba muestra el total.
 * La columna más alta se resalta. Sirve para cargas de trabajo o conteos pequeños (hasta ~10).
 *   <DotMatrixChart data={[{ label: 'Ana', value: 7 }]} unit={['proyecto', 'proyectos']} />
 */
export function DotMatrixChart({ data, unit }: DotMatrixChartProps) {
  const max = Math.max(...data.map((item) => item.value), 0)
  return (
    <ul className="flex items-end justify-between gap-2">
      {data.map((item) => {
        const isMax = item.value === max && max > 0
        return (
          <li key={item.label} className="flex min-w-0 flex-1 flex-col items-center" title={`${item.label}: ${item.value} ${item.value === 1 ? unit[0] : unit[1]}`}>
            <div className="flex flex-col-reverse items-center gap-0.5" aria-hidden>
              {Array.from({ length: Math.max(item.value, 1) }, (_, index) => {
                const isTop = index === Math.max(item.value, 1) - 1
                return (
                  <span
                    key={index}
                    className={cn(
                      'tabular flex size-7 items-center justify-center rounded-full text-[11px] font-semibold',
                      isTop ? (isMax ? 'bg-brand-strong text-white' : 'bg-ink text-white') : 'ring-1 ring-ink/70 ring-inset',
                    )}
                  >
                    {isTop ? String(item.value).padStart(2, '0') : null}
                  </span>
                )
              })}
            </div>
            <span className="mt-2 w-full truncate text-center text-xs text-muted">{item.label}</span>
            <span className="sr-only">
              {item.value} {item.value === 1 ? unit[0] : unit[1]}
            </span>
          </li>
        )
      })}
    </ul>
  )
}
