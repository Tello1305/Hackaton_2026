import { Bar, CartesianGrid, BarChart as RechartsBarChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { formatCompact, formatNumber } from '@/lib/format'
import { ChartLegend } from './chart-legend'
import { AXIS_TICK, GRID_STROKE, seriesColor, type ChartSeries } from './chart-theme'
import { ChartTooltip } from './chart-tooltip'

interface BarChartProps<T extends object> {
  data: T[]
  /** Campo con el nombre de cada categoría: "area". */
  categoryKey: keyof T & string
  series: ChartSeries[]
  /** Apila las series una sobre otra en lugar de ponerlas lado a lado. */
  stacked?: boolean
  /** Barras horizontales: útil cuando los nombres de categoría son largos. */
  horizontal?: boolean
  height?: number
  valueFormatter?: (value: number) => string
  /** Para conteos (avances, personas...): el eje de valores solo muestra números enteros. */
  wholeNumbers?: boolean
}

/**
 * Comparación entre categorías.
 *   <BarChart data={porArea} categoryKey="area" series={[{ key: 'total', label: 'Total' }]} />
 */
export function BarChart<T extends object>({ data, categoryKey, series, stacked, horizontal, height = 260, valueFormatter = formatNumber, wholeNumbers }: BarChartProps<T>) {
  const categoryAxis = { dataKey: categoryKey as string, tick: AXIS_TICK, tickLine: false, axisLine: { stroke: GRID_STROKE }, tickMargin: 8 }
  const valueAxis = { tick: AXIS_TICK, tickLine: false, axisLine: false, tickFormatter: formatCompact, allowDecimals: !wholeNumbers }
  return (
    <figure>
      {series.length > 1 && (
        <figcaption className="mb-3">
          <ChartLegend items={series} />
        </figcaption>
      )}
      <ResponsiveContainer width="100%" height={height}>
        <RechartsBarChart data={data} layout={horizontal ? 'vertical' : 'horizontal'} margin={{ top: 8, right: 8, bottom: 0, left: 0 }} barCategoryGap="28%" barGap={2}>
          <CartesianGrid stroke={GRID_STROKE} vertical={!!horizontal} horizontal={!horizontal} />
          {horizontal ? (
            <>
              <XAxis type="number" {...valueAxis} />
              <YAxis type="category" {...categoryAxis} width={110} />
            </>
          ) : (
            <>
              <XAxis {...categoryAxis} />
              <YAxis {...valueAxis} width={44} />
            </>
          )}
          <Tooltip content={<ChartTooltip valueFormatter={valueFormatter} />} cursor={{ fill: 'var(--color-sunken)', opacity: 0.5 }} />
          {series.map((item, index) => {
            const isLastOfStack = !stacked || index === series.length - 1
            const radius: [number, number, number, number] = !isLastOfStack ? [0, 0, 0, 0] : horizontal ? [0, 4, 4, 0] : [4, 4, 0, 0]
            return (
              <Bar
                key={item.key}
                dataKey={item.key}
                name={item.label}
                fill={seriesColor(index)}
                stackId={stacked ? 'stack' : undefined}
                radius={radius}
                maxBarSize={36}
                stroke="var(--color-surface)"
                strokeWidth={stacked ? 2 : 0}
              />
            )
          })}
        </RechartsBarChart>
      </ResponsiveContainer>
    </figure>
  )
}
