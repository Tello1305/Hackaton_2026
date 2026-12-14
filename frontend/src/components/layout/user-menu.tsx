import { ChevronDown, LogOut, UserRound } from 'lucide-react'
import { useNavigate } from 'react-router'
import { Avatar } from '@/components/ui/avatar'
import { DropdownMenu, DropdownMenuItem, DropdownMenuLabel, DropdownMenuSeparator } from '@/components/ui/dropdown-menu'
import { useAuth } from '@/features/auth/auth-context'
import { ROLE_LABELS } from '@/features/auth/types'

/** Píldora con la persona que tiene la sesión; abre el menú de la cuenta. */
export function UserMenu() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  if (!user) return null

  return (
    <DropdownMenu
      trigger={
        <button type="button" className="flex items-center gap-2.5 rounded-full bg-raised py-1.5 pr-3 pl-1.5 text-left ring-1 ring-line ring-inset hover:bg-surface" aria-label={`Cuenta de ${user.name}`}>
          <Avatar name={user.name} />
          <span className="hidden min-w-0 sm:block">
            <span className="block max-w-36 truncate text-sm leading-tight font-medium">{user.name}</span>
            <span className="block text-xs leading-tight text-muted">{ROLE_LABELS[user.role]}</span>
          </span>
          <ChevronDown className="size-4 text-muted" aria-hidden />
        </button>
      }
    >
      <DropdownMenuLabel>{user.email}</DropdownMenuLabel>
      <DropdownMenuItem onSelect={() => navigate('/perfil')}>
        <UserRound aria-hidden />
        Mi perfil
      </DropdownMenuItem>
      <DropdownMenuSeparator />
      <DropdownMenuItem onSelect={logout}>
        <LogOut aria-hidden />
        Cerrar sesión
      </DropdownMenuItem>
    </DropdownMenu>
  )
}
