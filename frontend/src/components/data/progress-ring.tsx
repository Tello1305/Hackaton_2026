import { cn } from '@/lib/utils'

const tones = { success: 'text-success', warning: 'text-[#d99a06]', danger: 'text-danger', brand: 'text-brand' }

/** Anillo pequeño de porcentaje, para celdas de tabla: <ProgressRing value={65} tone="warning" /> */
export function ProgressRing({ value, tone = 'brand', size = 36 }: { value: number; tone?: keyof typeof tones; size?: number }) {
  const clamped = Math.min(100, Math.max(0, value))
  const stroke = 3.5
  const radius = (size - stroke) / 2
  const circumference = 2 * Math.PI * radius
  return (
    <span role="img" aria-label={`${clamped} %`} className="relative inline-flex items-center justify-center" style={{ width: size, height: size }}>
      <svg width={size} height={size} className="-rotate-90" aria-hidden>
        <circle cx={size / 2} cy={size / 2} r={radius} fill="none" strokeWidth={stroke} className="stroke-sunken" />
        <circle
          cx={size / 2}
          cy={size / 2}
          r={radius}
          fill="none"
          strokeWidth={stroke}
          strokeLinecap="round"
          stroke="currentColor"
          strokeDasharray={circumference}
          strokeDashoffset={circumference * (1 - clamped / 100)}
          className={cn(tones[tone])}
        />
      </svg>
      <span className="tabular absolute text-[10px] font-semibold">{clamped}%</span>
    </span>
  )
}
