import {
  flexRender,
  getCoreRowModel,
  getSortedRowModel,
  useReactTable,
  type ColumnDef,
  type SortingState,
} from '@tanstack/react-table'
import { ArrowDown, ArrowUp, ChevronsUpDown } from 'lucide-react'
import { useState, type ReactNode } from 'react'
import { Skeleton } from '@/components/ui/skeleton'
import { cn } from '@/lib/utils'

declare module '@tanstack/react-table' {
  // Permite alinear una columna: meta: { align: 'right' }
  // eslint-disable-next-line @typescript-eslint/no-unused-vars
  interface ColumnMeta<TData, TValue> {
    align?: 'left' | 'right' | 'center'
  }
}

interface DataTableProps<T> {
  /** Definición de columnas (ver ejemplo en features/items/pages/items-page.tsx). */
  columns: ColumnDef<T, any>[] // eslint-disable-line @typescript-eslint/no-explicit-any
  data: T[]
  loading?: boolean
  /** Qué mostrar cuando no hay filas: normalmente un <EmptyState />. */
  empty?: ReactNode
  /** Descripción de la tabla para lectores de pantalla. */
  caption: string
}

const alignClass = { left: 'text-left', right: 'text-right', center: 'text-center' }

/**
 * Tabla de datos con ordenamiento al pulsar el encabezado.
 * La paginación va aparte, con <Pagination />, cuando el backend entrega los datos por páginas.
 */
export function DataTable<T>({ columns, data, loading, empty, caption }: DataTableProps<T>) {
  const [sorting, setSorting] = useState<SortingState>([])
  const table = useReactTable({
    data,
    columns,
    state: { sorting },
    onSortingChange: setSorting,
    getCoreRowModel: getCoreRowModel(),
    getSortedRowModel: getSortedRowModel(),
  })

  if (!loading && data.length === 0 && empty) return <>{empty}</>

  return (
    <div className="overflow-x-auto">
      <table className="w-full min-w-xl border-collapse text-sm">
        <caption className="sr-only">{caption}</caption>
        <thead>
          {table.getHeaderGroups().map((group) => (
            <tr key={group.id} className="border-b border-line">
              {group.headers.map((header) => {
                const sorted = header.column.getIsSorted()
                const align = header.column.columnDef.meta?.align ?? 'left'
                const title = flexRender(header.column.columnDef.header, header.getContext())
                return (
                  <th
                    key={header.id}
                    scope="col"
                    aria-sort={sorted === 'asc' ? 'ascending' : sorted === 'desc' ? 'descending' : undefined}
                    className={cn('px-3 py-2.5 font-semibold whitespace-nowrap first:pl-0 last:pr-0', alignClass[align])}
                  >
                    {header.column.getCanSort() ? (
                      <button type="button" onClick={header.column.getToggleSortingHandler()} className="inline-flex items-center gap-1 rounded hover:text-brand-strong">
                        {title}
                        {sorted === 'asc' ? (
                          <ArrowUp className="size-3.5" aria-hidden />
                        ) : sorted === 'desc' ? (
                          <ArrowDown className="size-3.5" aria-hidden />
                        ) : (
                          <ChevronsUpDown className="size-3.5 text-muted/60" aria-hidden />
                        )}
                      </button>
                    ) : (
                      title
                    )}
                  </th>
                )
              })}
            </tr>
          ))}
        </thead>
        <tbody>
          {loading
            ? Array.from({ length: 5 }, (_, row) => (
                <tr key={row} className="border-b border-line/60 last:border-0">
                  {columns.map((_, column) => (
                    <td key={column} className="px-3 py-3.5 first:pl-0 last:pr-0">
                      <Skeleton className="h-4 w-full max-w-40" />
                    </td>
                  ))}
                </tr>
              ))
            : table.getRowModel().rows.map((row) => (
                <tr key={row.id} className="border-b border-line/60 last:border-0">
                  {row.getVisibleCells().map((cell) => (
                    <td key={cell.id} className={cn('px-3 py-3 first:pl-0 last:pr-0', alignClass[cell.column.columnDef.meta?.align ?? 'left'])}>
                      {flexRender(cell.column.columnDef.cell, cell.getContext())}
                    </td>
                  ))}
                </tr>
              ))}
        </tbody>
      </table>
    </div>
  )
}
