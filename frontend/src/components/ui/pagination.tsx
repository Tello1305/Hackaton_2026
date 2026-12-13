import { ChevronLeft, ChevronRight } from 'lucide-react'
import { formatNumber } from '@/lib/format'
import { Button } from './button'

interface PaginationProps {
  /** Página actual, empezando en 0 (igual que el backend). */
  page: number
  totalPages: number
  totalElements: number
  onPageChange: (page: number) => void
}

/** Controles de página para listas paginadas por el backend. */
export function Pagination({ page, totalPages, totalElements, onPageChange }: PaginationProps) {
  if (totalElements === 0) return null
  return (
    <nav aria-label="Paginación" className="flex flex-wrap items-center justify-between gap-3 pt-4 text-sm text-muted">
      <p>
        {formatNumber(totalElements)} {totalElements === 1 ? 'resultado' : 'resultados'}
      </p>
      <div className="flex items-center gap-2">
        <Button variant="secondary" size="icon-sm" aria-label="Página anterior" disabled={page <= 0} onClick={() => onPageChange(page - 1)}>
          <ChevronLeft />
        </Button>
        <span className="tabular px-1 text-ink">
          Página {page + 1} de {Math.max(1, totalPages)}
        </span>
        <Button variant="secondary" size="icon-sm" aria-label="Página siguiente" disabled={page >= totalPages - 1} onClick={() => onPageChange(page + 1)}>
          <ChevronRight />
        </Button>
      </div>
    </nav>
  )
}
