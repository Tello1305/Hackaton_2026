import { Search, X } from 'lucide-react'
import { useEffect, useState } from 'react'
import { cn } from '@/lib/utils'

interface SearchInputProps {
  value: string
  /** Se llama cuando la persona deja de escribir (300 ms), para no consultar en cada tecla. */
  onChange: (value: string) => void
  placeholder?: string
  label?: string
  className?: string
}

/** Buscador con espera: <SearchInput value={texto} onChange={setTexto} placeholder="Buscar por nombre" /> */
export function SearchInput({ value, onChange, placeholder = 'Buscar', label = 'Buscar', className }: SearchInputProps) {
  const [draft, setDraft] = useState(value)
  // Si el valor cambia desde fuera (por ejemplo, al limpiar filtros), el campo lo refleja
  const [lastValue, setLastValue] = useState(value)
  if (value !== lastValue) {
    setLastValue(value)
    setDraft(value)
  }

  useEffect(() => {
    if (draft === value) return
    const timer = setTimeout(() => onChange(draft), 300)
    return () => clearTimeout(timer)
  }, [draft, value, onChange])

  return (
    <div className={cn('relative', className)}>
      <Search className="pointer-events-none absolute top-1/2 left-3.5 size-4 -translate-y-1/2 text-muted" aria-hidden />
      <input
        type="search"
        aria-label={label}
        value={draft}
        onChange={(event) => setDraft(event.target.value)}
        placeholder={placeholder}
        className="h-10 w-full rounded-full bg-raised pr-9 pl-10 text-sm ring-1 ring-line ring-inset placeholder:text-muted/70 focus-visible:ring-2 focus-visible:ring-brand focus-visible:outline-none [&::-webkit-search-cancel-button]:hidden"
      />
      {draft && (
        <button
          type="button"
          aria-label="Borrar búsqueda"
          onClick={() => {
            setDraft('')
            onChange('')
          }}
          className="absolute top-1/2 right-2 flex size-6 -translate-y-1/2 items-center justify-center rounded-full text-muted hover:bg-sunken"
        >
          <X className="size-3.5" aria-hidden />
        </button>
      )}
    </div>
  )
}
