import { Area, AreaChart, CartesianGrid, Line, LineChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { formatCompact, formatNumber } from '@/lib/format'
import { ChartLegend } from './chart-legend'
import { AXIS_TICK, GRID_STROKE, seriesColor, type ChartSeries } from './chart-theme'
import { ChartTooltip } from './chart-tooltip'

interface TrendChartProps<T extends object> {
  data: T[]
  /** Campo del eje horizontal, normalmente el tiempo: "mes". */
  xKey: keyof T & string
  series: ChartSeries[]
  /** "area" rellena bajo la línea (una o dos series); "line" solo líneas (varias series). */
  kind?: 'area' | 'line'
  height?: number
  valueFormatter?: (value: number) => string
}

/**
 * Evolución en el tiempo (línea o área).
 *   <TrendChart data={ventas} xKey="mes" series={[{ key: 'ventas', label: 'Ventas' }]} />
 */
export function TrendChart<T extends object>({ data, xKey, series, kind = 'area', height = 260, valueFormatter = formatNumber }: TrendChartProps<T>) {
  const Chart = kind === 'area' ? AreaChart : LineChart
  return (
    <figure>
      {series.length > 1 && (
        <figcaption className="mb-3">
          <ChartLegend items={series} />
        </figcaption>
      )}
      <ResponsiveContainer width="100%" height={height}>
        <Chart data={data} margin={{ top: 8, right: 8, bottom: 0, left: 0 }}>
          <CartesianGrid stroke={GRID_STROKE} vertical={false} />
          <XAxis dataKey={xKey as string} tick={AXIS_TICK} tickLine={false} axisLine={{ stroke: GRID_STROKE }} tickMargin={8} />
          <YAxis tick={AXIS_TICK} tickLine={false} axisLine={false} width={44} tickFormatter={formatCompact} />
          <Tooltip content={<ChartTooltip valueFormatter={valueFormatter} />} cursor={{ stroke: 'var(--color-muted)', strokeDasharray: '3 3' }} />
          {series.map((item, index) =>
            kind === 'area' ? (
              <Area
                key={item.key}
                type="monotone"
                dataKey={item.key}
                name={item.label}
                stroke={seriesColor(index)}
                strokeWidth={2}
                fill={seriesColor(index)}
                fillOpacity={0.12}
                activeDot={{ r: 5, stroke: 'var(--color-surface)', strokeWidth: 2 }}
              />
            ) : (
              <Line
                key={item.key}
                type="monotone"
                dataKey={item.key}
                name={item.label}
                stroke={seriesColor(index)}
                strokeWidth={2}
                dot={false}
                activeDot={{ r: 5, stroke: 'var(--color-surface)', strokeWidth: 2 }}
              />
            ),
          )}
        </Chart>
      </ResponsiveContainer>
    </figure>
  )
}
