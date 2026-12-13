import { seriesColor } from './chart-theme'

/** Leyenda de un gráfico: un punto de color y el nombre de cada serie. */
export function ChartLegend({ items }: { items: { label: string; value?: string }[] }) {
  return (
    <ul className="flex flex-wrap gap-x-4 gap-y-1.5 text-xs">
      {items.map((item, index) => (
        <li key={item.label} className="flex items-center gap-1.5">
          <span className="size-2.5 rounded-full" style={{ background: seriesColor(index) }} aria-hidden />
          <span className="text-muted">{item.label}</span>
          {item.value && <span className="tabular font-semibold">{item.value}</span>}
        </li>
      ))}
    </ul>
  )
}
