import { LogOut, Sparkles } from 'lucide-react'
import { Link, NavLink } from 'react-router'
import { Tooltip } from '@/components/ui/tooltip'
import { NAVIGATION } from '@/config/navigation'
import { useAuth } from '@/features/auth/auth-context'
import { cn } from '@/lib/utils'
import { Logo } from './logo'

interface SidebarProps {
  /** Versión estrecha: solo iconos. */
  collapsed?: boolean
  /** Se llama al elegir una opción (para cerrar el menú en móviles). */
  onNavigate?: () => void
}

/** Menú lateral oscuro. Las opciones salen de config/navigation.ts y se filtran por rol. */
export function Sidebar({ collapsed, onNavigate }: SidebarProps) {
  const { hasRole, logout } = useAuth()
  const items = NAVIGATION.filter((item) => !item.roles || hasRole(...item.roles))

  return (
    <div className={cn('flex h-full flex-col bg-night py-6 text-white', collapsed ? 'items-center px-3' : 'px-4')}>
      <Link to="/" onClick={onNavigate} className="mb-8 rounded-lg px-1">
        <Logo onDark compact={collapsed} />
      </Link>

      <MaybeTooltip label="Preguntar a la IA" show={collapsed}>
        <Link
          to="/asistente"
          onClick={onNavigate}
          className={cn('mb-8 flex items-center gap-2.5 rounded-full bg-white text-sm font-medium whitespace-nowrap text-ink hover:bg-canvas', collapsed ? 'size-11 justify-center' : 'p-1.5 pr-4')}
        >
          <span className="flex size-8 shrink-0 items-center justify-center rounded-full bg-brand-strong text-white">
            <Sparkles className="size-4" aria-hidden />
          </span>
          {collapsed ? <span className="sr-only">Preguntar a la IA</span> : 'Preguntar a la IA'}
        </Link>
      </MaybeTooltip>

      <nav aria-label="Menú principal" className="flex-1 overflow-y-auto">
        <ul className="space-y-1">
          {items.map((item) => (
            <li key={item.to}>
              <MaybeTooltip label={item.label} show={collapsed}>
                <NavLink
                  to={item.to}
                  end={item.to === '/'}
                  onClick={onNavigate}
                  className={({ isActive }) =>
                    cn(
                      'group flex items-center gap-3 rounded-full text-sm transition-colors',
                      collapsed ? 'size-11 justify-center' : 'h-11 px-4',
                      isActive ? 'bg-white font-medium text-ink' : 'text-white/75 hover:bg-white/10 hover:text-white',
                    )
                  }
                >
                  {({ isActive }) => (
                    <>
                      <item.icon className={cn('size-[18px] shrink-0', isActive && 'text-brand-strong')} aria-hidden />
                      {collapsed ? (
                        <span className="sr-only">{item.badge ? `${item.label} (${item.badge})` : item.label}</span>
                      ) : (
                        <>
                          <span className="flex-1">{item.label}</span>
                          {item.badge && (
                            <span className={cn('rounded-full px-2 py-0.5 text-[10px] font-semibold tracking-wide uppercase', isActive ? 'bg-brand-soft text-brand-strong' : 'bg-white/15 text-white')}>
                              {item.badge}
                            </span>
                          )}
                        </>
                      )}
                    </>
                  )}
                </NavLink>
              </MaybeTooltip>
            </li>
          ))}
        </ul>
      </nav>

      <MaybeTooltip label="Cerrar sesión" show={collapsed}>
        <button
          type="button"
          onClick={logout}
          className={cn('mt-4 flex items-center gap-3 rounded-full text-sm text-white/75 hover:bg-white/10 hover:text-white', collapsed ? 'size-11 justify-center' : 'h-11 px-4')}
        >
          <LogOut className="size-[18px] shrink-0" aria-hidden />
          {collapsed ? <span className="sr-only">Cerrar sesión</span> : 'Cerrar sesión'}
        </button>
      </MaybeTooltip>
    </div>
  )
}

/** En el menú estrecho, cada icono muestra su nombre al pasar el cursor. */
function MaybeTooltip({ label, show, children }: { label: string; show?: boolean; children: React.ReactElement }) {
  return show ? (
    <Tooltip label={label} side="right">
      {children}
    </Tooltip>
  ) : (
    children
  )
}
