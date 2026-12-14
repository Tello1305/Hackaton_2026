import { format, getISODay, parseISO } from 'date-fns'
import { es } from 'date-fns/locale'

interface CalendarHeatmapProps {
  /** Un valor por día, del más antiguo al más reciente. Las fechas van como "2026-12-14". */
  data: { date: string; value: number }[]
  /** Cómo se llama lo que se cuenta: ['avance', 'avances']. */
  unit: [singular: string, plural: string]
}

/** De menos a más: un solo color que se oscurece. El primero es "nada ese día". */
const STEPS = ['var(--color-sunken)', '#c3cdf7', '#8d9df0', '#4d66e8', '#0f22b0']
const WEEKDAYS = ['Lun', 'Mar', 'Mié', 'Jue', 'Vie', 'Sáb', 'Dom']

/**
 * Mapa de calor por día: una columna por semana y una fila por día de la semana; cuanto más oscuro, más hubo.
 *   <CalendarHeatmap data={[{ date: '2026-12-14', value: 3 }]} unit={['avance', 'avances']} />
 */
export function CalendarHeatmap({ data, unit }: CalendarHeatmapProps) {
  const max = Math.max(0, ...data.map((day) => day.value))
  const stepOf = (value: number) => (value === 0 || max === 0 ? 0 : Math.min(4, Math.ceil((value / max) * 4)))
  const describe = (day: { date: string; value: number }) =>
    `${format(parseISO(day.date), "EEEE d 'de' MMMM", { locale: es })}: ${day.value} ${day.value === 1 ? unit[0] : unit[1]}`

  // Semanas de lunes a domingo; los huecos del principio y del final quedan vacíos
  const weeks: ((typeof data)[number] | null)[][] = []
  for (const day of data) {
    const weekday = getISODay(parseISO(day.date)) - 1
    if (weeks.length === 0 || weekday === 0) weeks.push(Array.from({ length: 7 }, () => null))
    weeks[weeks.length - 1][weekday] = day
  }

  return (
    <figure>
      <div className="flex gap-2" role="img" aria-label={`Mapa de calor de ${unit[1]} por día. El día con más tuvo ${max}.`}>
        <div className="grid grid-rows-7 gap-1 pt-5 text-xs text-muted" aria-hidden>
          {WEEKDAYS.map((weekday) => (
            <span key={weekday} className="flex h-7 items-center">
              {weekday}
            </span>
          ))}
        </div>
        <div className="flex min-w-0 flex-1 gap-1">
          {weeks.map((week, index) => {
            const first = week.find((day) => day !== null)
            return (
              <div key={index} className="flex min-w-0 flex-1 flex-col gap-1">
                <span className="h-4 truncate text-xs text-muted" aria-hidden>
                  {first ? format(parseISO(first.date), 'd MMM', { locale: es }) : ''}
                </span>
                {week.map((day, weekday) =>
                  day === null ? (
                    <span key={weekday} className="h-7" />
                  ) : (
                    <span
                      key={weekday}
                      title={describe(day)}
                      className="tabular flex h-7 items-center justify-center rounded-md text-[11px] font-semibold"
                      style={{ background: STEPS[stepOf(day.value)], color: stepOf(day.value) >= 3 ? '#ffffff' : 'var(--color-ink)' }}
                    >
                      {day.value > 0 ? day.value : ''}
                    </span>
                  ),
                )}
              </div>
            )
          })}
        </div>
      </div>
      <figcaption className="mt-3 flex items-center justify-end gap-1.5 text-xs text-muted">
        Menos
        {STEPS.map((color) => (
          <span key={color} className="size-3.5 rounded-sm" style={{ background: color }} aria-hidden />
        ))}
        Más
      </figcaption>
      {/* Los mismos datos como lista, para lectores de pantalla */}
      <ul className="sr-only">
        {data
          .filter((day) => day.value > 0)
          .map((day) => (
            <li key={day.date}>{describe(day)}</li>
          ))}
      </ul>
    </figure>
  )
}
