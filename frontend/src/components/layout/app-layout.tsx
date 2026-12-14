import { ChevronLeft, Menu } from 'lucide-react'
import { Dialog } from 'radix-ui'
import { useEffect, useState } from 'react'
import { Outlet, useLocation } from 'react-router'
import { prefetchMainPages } from '@/app/pages'
import { cn } from '@/lib/utils'
import { HelpBubble } from './help-bubble'
import { Logo } from './logo'
import { Sidebar } from './sidebar'
import { UserMenu } from './user-menu'

const COLLAPSED_KEY = 'nexo.sidebar-collapsed'

/**
 * Marco de todas las pantallas con sesión:
 * menú lateral oscuro a la izquierda y, a la derecha, el panel claro donde se dibuja cada página (<Outlet />).
 */
export function AppLayout() {
  const [collapsed, setCollapsed] = useState(() => localStorage.getItem(COLLAPSED_KEY) === '1')
  const [mobileOpen, setMobileOpen] = useState(false)
  const location = useLocation()

  // Con la sesión ya abierta, descarga en segundo plano las pantallas más usadas
  useEffect(() => {
    prefetchMainPages()
  }, [])
  useEffect(() => {
    localStorage.setItem(COLLAPSED_KEY, collapsed ? '1' : '0')
  }, [collapsed])
  // Al cambiar de pantalla, vuelve arriba
  useEffect(() => {
    window.scrollTo(0, 0)
  }, [location.pathname])

  return (
    <div className="min-h-dvh bg-night print:bg-white">
      {/* Menú fijo en pantallas grandes */}
      <aside className={cn('fixed inset-y-0 left-0 z-30 hidden transition-[width] duration-200 lg:block print:hidden', collapsed ? 'w-[4.5rem]' : 'w-60')}>
        <Sidebar collapsed={collapsed} />
      </aside>
      <button
        type="button"
        onClick={() => setCollapsed((current) => !current)}
        aria-label={collapsed ? 'Ampliar el menú' : 'Reducir el menú'}
        aria-expanded={!collapsed}
        className={cn(
          'fixed top-7 z-40 hidden size-7 -translate-x-1/2 items-center justify-center rounded-full bg-raised text-ink shadow-sm ring-1 ring-line transition-[left] duration-200 hover:bg-canvas lg:flex print:hidden',
          collapsed ? 'left-[4.5rem]' : 'left-60',
        )}
      >
        <ChevronLeft className={cn('size-4 transition-transform', collapsed && 'rotate-180')} aria-hidden />
      </button>

      {/* Menú deslizable en móviles */}
      <Dialog.Root open={mobileOpen} onOpenChange={setMobileOpen}>
        <Dialog.Portal>
          <Dialog.Overlay className="fixed inset-0 z-40 animate-fade-in bg-night/50 lg:hidden" />
          <Dialog.Content className="fixed inset-y-0 left-0 z-50 w-64 animate-fade-in lg:hidden">
            <Dialog.Title className="sr-only">Menú principal</Dialog.Title>
            <Dialog.Description className="sr-only">Navegación entre las pantallas del sistema</Dialog.Description>
            <Sidebar onNavigate={() => setMobileOpen(false)} />
          </Dialog.Content>
        </Dialog.Portal>
      </Dialog.Root>

      <div className={cn('transition-[padding] duration-200 print:pl-0', collapsed ? 'lg:pl-[4.5rem]' : 'lg:pl-60')}>
        <div className="relative min-h-dvh bg-canvas lg:rounded-l-[2rem] print:bg-white">
          {/* Barra superior en móviles */}
          <div className="sticky top-0 z-20 flex items-center justify-between gap-3 bg-canvas/95 px-4 py-3 backdrop-blur lg:hidden print:hidden">
            <button type="button" onClick={() => setMobileOpen(true)} aria-label="Abrir el menú" className="flex size-10 items-center justify-center rounded-full bg-raised ring-1 ring-line">
              <Menu className="size-5" aria-hidden />
            </button>
            <Logo />
            <UserMenu />
          </div>
          {/* Menú de la cuenta en pantallas grandes, alineado con el título de la página */}
          <div className="absolute top-6 right-8 z-10 hidden lg:block print:hidden">
            <UserMenu />
          </div>

          <main className="mx-auto w-full max-w-[90rem] px-4 pt-2 pb-10 sm:px-6 lg:px-8 lg:pt-6">
            <Outlet />
          </main>
          <HelpBubble />
        </div>
      </div>
    </div>
  )
}
