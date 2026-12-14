import { formatNumber } from '@/lib/format'

export interface GaugeSegment {
  label: string
  value: number
  /** Color del tramo. Usa los colores de estado: var(--color-success), var(--color-brand)... */
  color: string
}

interface GaugeChartProps {
  /** Porcentaje que se muestra en el centro (0 a 100). */
  value: number
  /** Texto bajo el porcentaje: "Completado". */
  label: string
  /** Tramos del arco, proporcionales a su valor. */
  segments: GaugeSegment[]
}

const WIDTH = 300
const CENTER_X = WIDTH / 2
const CENTER_Y = 150
const RADIUS = 112
const STROKE = 14
const GAP_DEGREES = 9

/** Punto sobre el arco: 180° es el extremo izquierdo y 0° el derecho. */
function point(angle: number, radius: number) {
  const radians = (angle * Math.PI) / 180
  return [CENTER_X + radius * Math.cos(radians), CENTER_Y - radius * Math.sin(radians)] as const
}

function arcPath(from: number, to: number) {
  const [x1, y1] = point(from, RADIUS)
  const [x2, y2] = point(to, RADIUS)
  return `M ${x1} ${y1} A ${RADIUS} ${RADIUS} 0 0 1 ${x2} ${y2}`
}

/**
 * Medidor semicircular: un porcentaje central y un arco repartido en tramos.
 *   <GaugeChart value={72} label="Completado" segments={[{ label: 'Completados', value: 26, color: 'var(--color-success)' }, ...]} />
 */
export function GaugeChart({ value, label, segments }: GaugeChartProps) {
  const total = segments.reduce((sum, segment) => sum + segment.value, 0)
  const visible = segments.filter((segment) => segment.value > 0)
  const usable = 180 - GAP_DEGREES * Math.max(0, visible.length - 1)

  // Cada tramo empieza donde terminó el anterior (más una separación)
  const arcs = visible.reduce<(GaugeSegment & { from: number; to: number })[]>((done, segment) => {
    const from = done.length === 0 ? 180 : done[done.length - 1].to - GAP_DEGREES
    const sweep = total > 0 ? (segment.value / total) * usable : 0
    return [...done, { ...segment, from, to: from - sweep }]
  }, [])

  const ticks = Array.from({ length: 41 }, (_, index) => 180 - (index * 180) / 40)

  return (
    <figure>
      <svg viewBox={`0 0 ${WIDTH} 172`} className="mx-auto block w-full max-w-xs" role="img" aria-label={`${value} % ${label}`}>
        {ticks.map((angle, index) => {
          const isMajor = index % 10 === 0 && index !== 0 && index !== 40
          const [x1, y1] = point(angle, RADIUS + 14)
          const [x2, y2] = point(angle, RADIUS + (isMajor ? 24 : 19))
          return <line key={angle} x1={x1} y1={y1} x2={x2} y2={y2} stroke="var(--color-muted)" strokeOpacity={isMajor ? 0.9 : 0.4} strokeWidth={1} />
        })}
        {arcs.map((arc) => (
          <path key={arc.label} d={arcPath(arc.from, arc.to)} fill="none" stroke={arc.color} strokeWidth={STROKE} strokeLinecap="round" />
        ))}
        <text x={CENTER_X} y={CENTER_Y - 22} textAnchor="middle" className="fill-ink font-display text-[40px] font-semibold">
          {value}%
        </text>
        <text x={CENTER_X} y={CENTER_Y} textAnchor="middle" className="fill-muted text-[13px]">
          {label}
        </text>
        <text x={point(180, RADIUS + 14)[0]} y={CENTER_Y + 18} textAnchor="middle" className="fill-muted text-[11px]">
          0
        </text>
        <text x={point(0, RADIUS + 14)[0]} y={CENTER_Y + 18} textAnchor="middle" className="fill-muted text-[11px]">
          100
        </text>
      </svg>
      <figcaption className="mt-3 grid grid-cols-2 gap-x-4 gap-y-3 sm:grid-cols-4">
        <div>
          <p className="tabular font-display text-xl font-semibold">{formatNumber(total)}</p>
          <p className="text-xs text-muted">Total</p>
        </div>
        {segments.map((segment) => (
          <div key={segment.label}>
            <p className="tabular flex items-center gap-1.5 font-display text-xl font-semibold">
              <span className="size-2.5 rounded-full" style={{ background: segment.color }} aria-hidden />
              {formatNumber(segment.value)}
            </p>
            <p className="text-xs text-muted">{segment.label}</p>
          </div>
        ))}
      </figcaption>
    </figure>
  )
}
