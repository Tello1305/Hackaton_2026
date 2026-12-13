import { Area, AreaChart, ResponsiveContainer } from 'recharts'

/** Mini gráfico de tendencia sin ejes, para acompañar una cifra: <Sparkline data={[3, 5, 4, 8]} label="Tendencia de ventas" /> */
export function Sparkline({ data, label, color = 'var(--color-chart-1)', height = 40 }: { data: number[]; label: string; color?: string; height?: number }) {
  const points = data.map((value, index) => ({ index, value }))
  return (
    <div role="img" aria-label={label} style={{ height }}>
      <ResponsiveContainer width="100%" height="100%">
        <AreaChart data={points} margin={{ top: 2, right: 0, bottom: 0, left: 0 }}>
          <Area type="monotone" dataKey="value" stroke={color} strokeWidth={2} fill={color} fillOpacity={0.12} isAnimationActive={false} />
        </AreaChart>
      </ResponsiveContainer>
    </div>
  )
}
