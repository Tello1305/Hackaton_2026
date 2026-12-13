import type { ColumnDef } from '@tanstack/react-table'
import { PackageSearch, Pencil, Plus, Trash2 } from 'lucide-react'
import { useMemo, useState } from 'react'
import { toast } from 'sonner'
import { DataTable } from '@/components/data/data-table'
import { EmptyState } from '@/components/data/empty-state'
import { ErrorState } from '@/components/data/error-state'
import { SearchInput } from '@/components/data/search-input'
import { PageHeader } from '@/components/layout/page-header'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card } from '@/components/ui/card'
import { ConfirmDialog } from '@/components/ui/confirm-dialog'
import { Select } from '@/components/ui/select'
import { Tooltip } from '@/components/ui/tooltip'
import { useAuth } from '@/features/auth/auth-context'
import { errorMessage } from '@/lib/api-error'
import { formatRelative } from '@/lib/format'
import { ItemFormDialog } from '../components/item-form-dialog'
import { useItemMutations, useItems } from '../hooks'
import { ITEM_STATUSES, type Item } from '../types'

const ALL = 'ALL'
const statusFilterOptions = [{ value: ALL, label: 'Todos los estados' }, ...ITEM_STATUSES.map(({ value, label }) => ({ value, label }))]

/**
 * PANTALLA DE EJEMPLO: lista + crear + editar + eliminar.
 * Para tu entidad real, copia la carpeta features/items completa y cambia nombres y campos.
 */
export function ItemsPage() {
  const { hasRole } = useAuth()
  // Eliminar es solo para ADMIN y SUPERVISOR (el backend también lo valida)
  const canDelete = hasRole('ADMIN', 'SUPERVISOR')

  const [name, setName] = useState('')
  const [status, setStatus] = useState(ALL)
  const [formOpen, setFormOpen] = useState(false)
  const [editing, setEditing] = useState<Item | undefined>()
  const [deleting, setDeleting] = useState<Item | null>(null)

  const items = useItems({ name: name || undefined, status: status === ALL ? undefined : status })
  const { remove } = useItemMutations()

  const openCreate = () => {
    setEditing(undefined)
    setFormOpen(true)
  }

  const columns = useMemo<ColumnDef<Item>[]>(
    () => [
      {
        header: 'Nombre',
        accessorKey: 'name',
        cell: ({ row }) => (
          <div className="max-w-md">
            <p className="font-medium">{row.original.name}</p>
            {row.original.description && <p className="truncate text-muted">{row.original.description}</p>}
          </div>
        ),
      },
      {
        header: 'Estado',
        accessorKey: 'status',
        cell: ({ row }) => {
          const known = ITEM_STATUSES.find((option) => option.value === row.original.status)
          return <Badge tone={known?.tone ?? 'info'}>{known?.label ?? row.original.status}</Badge>
        },
      },
      { header: 'Última actualización', accessorKey: 'updatedAt', cell: ({ row }) => <span className="text-muted">{formatRelative(row.original.updatedAt)}</span> },
      {
        id: 'actions',
        header: () => <span className="sr-only">Acciones</span>,
        enableSorting: false,
        meta: { align: 'right' },
        cell: ({ row }) => (
          <div className="flex justify-end gap-1">
            <Tooltip label="Editar">
              <Button
                variant="ghost"
                size="icon-sm"
                aria-label={`Editar ${row.original.name}`}
                onClick={() => {
                  setEditing(row.original)
                  setFormOpen(true)
                }}
              >
                <Pencil />
              </Button>
            </Tooltip>
            {canDelete && (
              <Tooltip label="Eliminar">
                <Button variant="ghost" size="icon-sm" aria-label={`Eliminar ${row.original.name}`} onClick={() => setDeleting(row.original)}>
                  <Trash2 />
                </Button>
              </Tooltip>
            )}
          </div>
        ),
      },
    ],
    [canDelete],
  )

  const confirmDelete = async () => {
    if (!deleting) return
    try {
      await remove.mutateAsync(deleting.id)
      toast.success('Item eliminado')
      setDeleting(null)
    } catch (error) {
      toast.error(errorMessage(error))
    }
  }

  const hasFilters = name !== '' || status !== ALL

  return (
    <>
      <PageHeader
        title="Items"
        description="Módulo de ejemplo: sirve de plantilla para las entidades reales del sistema."
        actions={
          <Button onClick={openCreate}>
            <Plus />
            Nuevo item
          </Button>
        }
      />

      <Card>
        <div className="mb-4 flex flex-wrap items-center gap-3">
          <SearchInput value={name} onChange={setName} placeholder="Buscar por nombre" label="Buscar items" className="w-full sm:w-72" />
          <Select appearance="pill" aria-label="Filtrar por estado" options={statusFilterOptions} value={status} onValueChange={setStatus} className="w-48" />
        </div>

        {items.isError ? (
          <ErrorState message={errorMessage(items.error)} onRetry={() => items.refetch()} />
        ) : (
          <DataTable
            caption="Items"
            columns={columns}
            data={items.data ?? []}
            loading={items.isPending}
            empty={
              hasFilters ? (
                <EmptyState icon={PackageSearch} title="Ningún item coincide con la búsqueda" description="Prueba con otro nombre u otro estado." />
              ) : (
                <EmptyState title="Todavía no hay items" description="Crea el primero o pídele al asistente que lo haga por ti." action={<Button onClick={openCreate}>Nuevo item</Button>} />
              )
            }
          />
        )}
      </Card>

      <ItemFormDialog open={formOpen} onOpenChange={setFormOpen} item={editing} />
      <ConfirmDialog
        open={deleting !== null}
        onOpenChange={(open) => !open && setDeleting(null)}
        title="Eliminar item"
        description={deleting ? `"${deleting.name}" se borrará. Esta acción no se puede deshacer.` : ''}
        confirmLabel="Eliminar"
        destructive
        loading={remove.isPending}
        onConfirm={confirmDelete}
      />
    </>
  )
}
