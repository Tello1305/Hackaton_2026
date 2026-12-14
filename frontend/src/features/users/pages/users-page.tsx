import type { ColumnDef } from '@tanstack/react-table'
import { CircleCheck, CircleOff, Ellipsis, KeyRound, Pencil, Plus, Trash2, UserSearch } from 'lucide-react'
import { useMemo, useState } from 'react'
import { toast } from 'sonner'
import { DataTable } from '@/components/data/data-table'
import { EmptyState } from '@/components/data/empty-state'
import { ErrorState } from '@/components/data/error-state'
import { SearchInput } from '@/components/data/search-input'
import { PageHeader } from '@/components/layout/page-header'
import { Avatar } from '@/components/ui/avatar'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card } from '@/components/ui/card'
import { ConfirmDialog } from '@/components/ui/confirm-dialog'
import { DropdownMenu, DropdownMenuItem, DropdownMenuSeparator } from '@/components/ui/dropdown-menu'
import { Pagination } from '@/components/ui/pagination'
import { Select } from '@/components/ui/select'
import { useAuth } from '@/features/auth/auth-context'
import { RoleBadge } from '@/features/auth/components/role-badge'
import { ROLE_LABELS, ROLES, type Role } from '@/features/auth/types'
import { errorMessage } from '@/lib/api-error'
import { formatDate } from '@/lib/format'
import { ResetPasswordDialog } from '../components/reset-password-dialog'
import { UserFormDialog } from '../components/user-form-dialog'
import { useUserMutations, useUsers } from '../hooks'
import type { User } from '../types'

const ALL_ROLES = 'ALL'
const roleFilterOptions = [{ value: ALL_ROLES, label: 'Todos los roles' }, ...ROLES.map((role) => ({ value: role, label: ROLE_LABELS[role] }))]

export function UsersPage() {
  const { user: currentUser } = useAuth()
  const [search, setSearch] = useState('')
  const [role, setRole] = useState<string>(ALL_ROLES)
  const [page, setPage] = useState(0)

  const [formOpen, setFormOpen] = useState(false)
  const [editing, setEditing] = useState<User | undefined>()
  const [resetting, setResetting] = useState<User | null>(null)
  const [deleting, setDeleting] = useState<User | null>(null)

  const users = useUsers({ search: search || undefined, role: role === ALL_ROLES ? undefined : (role as Role), page, size: 10, sort: 'name,asc' })
  const { update, remove } = useUserMutations()

  const openCreate = () => {
    setEditing(undefined)
    setFormOpen(true)
  }

  const columns = useMemo<ColumnDef<User>[]>(() => {
    const toggleActive = async (target: User) => {
      try {
        await update.mutateAsync({ id: target.id, input: { name: target.name, email: target.email, phone: target.phone, role: target.role, active: !target.active } })
        toast.success(target.active ? 'Cuenta desactivada' : 'Cuenta activada')
      } catch (error) {
        toast.error(errorMessage(error))
      }
    }
    return [
      {
        header: 'Usuario',
        accessorKey: 'name',
        cell: ({ row }) => (
          <div className="flex items-center gap-3">
            <Avatar name={row.original.name} />
            <div className="min-w-0">
              <p className="truncate font-medium">
                {row.original.name}
                {row.original.id === currentUser?.id && <span className="ml-2 text-xs font-normal text-muted">(tú)</span>}
              </p>
              <p className="truncate text-muted">{row.original.email}</p>
            </div>
          </div>
        ),
      },
      {
        header: 'WhatsApp',
        accessorKey: 'phone',
        cell: ({ row }) =>
          row.original.phone ? <span className="tabular-nums">{row.original.phone}</span> : <span className="text-muted">Sin número</span>,
      },
      { header: 'Rol', accessorKey: 'role', cell: ({ row }) => <RoleBadge role={row.original.role} /> },
      {
        header: 'Estado',
        accessorKey: 'active',
        cell: ({ row }) =>
          row.original.active ? (
            <Badge tone="success">
              <CircleCheck aria-hidden />
              Activa
            </Badge>
          ) : (
            <Badge tone="neutral">
              <CircleOff aria-hidden />
              Inactiva
            </Badge>
          ),
      },
      { header: 'Alta', accessorKey: 'createdAt', cell: ({ row }) => <span className="text-muted">{formatDate(row.original.createdAt)}</span> },
      {
        id: 'actions',
        header: () => <span className="sr-only">Acciones</span>,
        enableSorting: false,
        meta: { align: 'right' },
        cell: ({ row }) => {
          const target = row.original
          const isSelf = target.id === currentUser?.id
          return (
            <DropdownMenu
              trigger={
                <Button variant="ghost" size="icon-sm" aria-label={`Acciones para ${target.name}`}>
                  <Ellipsis />
                </Button>
              }
            >
              <DropdownMenuItem
                onSelect={() => {
                  setEditing(target)
                  setFormOpen(true)
                }}
              >
                <Pencil aria-hidden />
                Editar
              </DropdownMenuItem>
              <DropdownMenuItem onSelect={() => setResetting(target)}>
                <KeyRound aria-hidden />
                Cambiar contraseña
              </DropdownMenuItem>
              {!isSelf && (
                <>
                  <DropdownMenuItem onSelect={() => toggleActive(target)}>
                    {target.active ? <CircleOff aria-hidden /> : <CircleCheck aria-hidden />}
                    {target.active ? 'Desactivar cuenta' : 'Activar cuenta'}
                  </DropdownMenuItem>
                  <DropdownMenuSeparator />
                  <DropdownMenuItem destructive onSelect={() => setDeleting(target)}>
                    <Trash2 aria-hidden />
                    Eliminar
                  </DropdownMenuItem>
                </>
              )}
            </DropdownMenu>
          )
        },
      },
    ]
  }, [currentUser?.id, update])

  const confirmDelete = async () => {
    if (!deleting) return
    try {
      await remove.mutateAsync(deleting.id)
      toast.success('Usuario eliminado')
      setDeleting(null)
    } catch (error) {
      toast.error(errorMessage(error))
    }
  }

  const hasFilters = search !== '' || role !== ALL_ROLES

  return (
    <>
      <PageHeader
        title="Usuarios"
        description="Quién puede entrar al sistema y con qué rol."
        actions={
          <Button onClick={openCreate}>
            <Plus />
            Nuevo usuario
          </Button>
        }
      />

      <Card>
        <div className="mb-4 flex flex-wrap items-center gap-3">
          <SearchInput
            value={search}
            onChange={(value) => {
              setSearch(value)
              setPage(0)
            }}
            placeholder="Buscar por nombre, email o número"
            label="Buscar usuarios"
            className="w-full sm:w-80"
          />
          <Select
            appearance="pill"
            aria-label="Filtrar por rol"
            options={roleFilterOptions}
            value={role}
            onValueChange={(value) => {
              setRole(value)
              setPage(0)
            }}
            className="w-44"
          />
        </div>

        {users.isError ? (
          <ErrorState message={errorMessage(users.error)} onRetry={() => users.refetch()} />
        ) : (
          <>
            <DataTable
              caption="Usuarios del sistema"
              columns={columns}
              data={users.data?.content ?? []}
              loading={users.isPending}
              empty={
                hasFilters ? (
                  <EmptyState icon={UserSearch} title="Ningún usuario coincide con la búsqueda" description="Prueba con otro nombre, otro email, otro número u otro rol." />
                ) : (
                  <EmptyState title="Todavía no hay usuarios" action={<Button onClick={openCreate}>Nuevo usuario</Button>} />
                )
              }
            />
            {users.data && (
              <Pagination page={users.data.page.number} totalPages={users.data.page.totalPages} totalElements={users.data.page.totalElements} onPageChange={setPage} />
            )}
          </>
        )}
      </Card>

      <UserFormDialog open={formOpen} onOpenChange={setFormOpen} user={editing} isSelf={editing?.id === currentUser?.id} />
      <ResetPasswordDialog user={resetting} onOpenChange={(open) => !open && setResetting(null)} />
      <ConfirmDialog
        open={deleting !== null}
        onOpenChange={(open) => !open && setDeleting(null)}
        title="Eliminar usuario"
        description={deleting ? `${deleting.name} perderá el acceso y su cuenta se borrará. Esta acción no se puede deshacer.` : ''}
        confirmLabel="Eliminar"
        destructive
        loading={remove.isPending}
        onConfirm={confirmDelete}
      />
    </>
  )
}
