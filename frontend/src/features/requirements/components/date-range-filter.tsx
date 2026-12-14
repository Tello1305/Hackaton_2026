import { format, startOfMonth, subDays } from 'date-fns'
import { Input } from '@/components/ui/input'
import type { DateRange } from '../types'

const DAY = 'yyyy-MM-dd'

/** Atajos de fechas que se pueden ofrecer junto al filtro. */
// eslint-disable-next-line react-refresh/only-export-components
export const datePresets = {
  today: (): DateRange => ({ from: format(new Date(), DAY), to: format(new Date(), DAY) }),
  last7Days: (): DateRange => ({ from: format(subDays(new Date(), 6), DAY), to: format(new Date(), DAY) }),
  thisMonth: (): DateRange => ({ from: format(startOfMonth(new Date()), DAY), to: format(new Date(), DAY) }),
}

interface DateRangeFilterProps {
  value: DateRange
  onChange: (value: DateRange) => void
}

/** Dos fechas, "desde" y "hasta". Cualquiera puede quedar vacía. */
export function DateRangeFilter({ value, onChange }: DateRangeFilterProps) {
  // Si al cambiar una fecha el rango queda al revés, la otra fecha se ajusta para que siga siendo válido
  const changeFrom = (from: string) => onChange({ from, to: value.to && from > value.to ? from : value.to })
  const changeTo = (to: string) => onChange({ from: value.from && to && to < value.from ? to : value.from, to })

  return (
    <div className="flex flex-wrap items-center gap-x-3 gap-y-2 text-sm">
      <label className="flex items-center gap-2">
        <span className="w-11 text-muted sm:w-auto">Desde</span>
        <Input type="date" value={value.from} onChange={(event) => changeFrom(event.target.value)} className="h-9 w-40" />
      </label>
      <label className="flex items-center gap-2">
        <span className="w-11 text-muted sm:w-auto">hasta</span>
        <Input type="date" value={value.to} onChange={(event) => changeTo(event.target.value)} className="h-9 w-40" />
      </label>
    </div>
  )
}
