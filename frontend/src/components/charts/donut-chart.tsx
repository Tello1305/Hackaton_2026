import { Cell, Pie, PieChart, ResponsiveContainer, Tooltip } from 'recharts'
import { formatNumber, formatPercent } from '@/lib/format'
import { seriesColor } from './chart-theme'
import { ChartTooltip } from './chart-tooltip'

interface DonutChartProps {
  /** Partes del total. Usa pocas (hasta 5); agrupa el resto en "Otros". */
  data: { name: string; value: number }[]
  /** Texto bajo la cifra central: "Total". */
  centerLabel?: string
  height?: number
  valueFormatter?: (value: number) => string
}

/**
 * Partes de un total.
 *   <DonutChart data={[{ name: 'Activos', value: 60 }, { name: 'Inactivos', value: 40 }]} centerLabel="Total" />
 */
export function DonutChart({ data, centerLabel = 'Total', height = 200, valueFormatter = formatNumber }: DonutChartProps) {
  const total = data.reduce((sum, item) => sum + item.value, 0)
  return (
    <figure className="flex flex-wrap items-center gap-x-6 gap-y-4">
      <div className="relative shrink-0" style={{ width: height, height }}>
        <ResponsiveContainer width="100%" height="100%">
          <PieChart>
            <Tooltip content={<ChartTooltip valueFormatter={valueFormatter} />} />
            <Pie data={data} dataKey="value" nameKey="name" innerRadius="68%" outerRadius="100%" paddingAngle={2} cornerRadius={4} stroke="none" startAngle={90} endAngle={-270}>
              {data.map((item, index) => (
                <Cell key={item.name} fill={seriesColor(index)} />
              ))}
            </Pie>
          </PieChart>
        </ResponsiveContainer>
        <div className="pointer-events-none absolute inset-0 flex flex-col items-center justify-center">
          <span className="tabular font-display text-2xl font-semibold">{valueFormatter(total)}</span>
          <span className="text-xs text-muted">{centerLabel}</span>
        </div>
      </div>
      <figcaption className="min-w-40 flex-1">
        <ul className="space-y-2 text-sm">
          {data.map((item, index) => (
            <li key={item.name} className="flex items-center gap-2">
              <span className="size-2.5 rounded-full" style={{ background: seriesColor(index) }} aria-hidden />
              <span className="text-muted">{item.name}</span>
              <span className="tabular ml-auto font-semibold">{valueFormatter(item.value)}</span>
              <span className="tabular w-11 text-right text-xs text-muted">{total > 0 ? formatPercent(item.value / total) : '0 %'}</span>
            </li>
          ))}
        </ul>
      </figcaption>
    </figure>
  )
}
