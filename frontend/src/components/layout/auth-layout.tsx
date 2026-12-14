import type { ReactNode } from 'react'
import { APP_TAGLINE } from '@/config/app'
import { Logo } from './logo'

interface AuthLayoutProps {
  title: string
  description: string
  children: ReactNode
  /** Enlace bajo el formulario: "¿No tienes cuenta? Regístrate". */
  footer: ReactNode
}

/** Marco de las pantallas sin sesión (login y registro): panel azul de BOSS + formulario. */
export function AuthLayout({ title, description, children, footer }: AuthLayoutProps) {
  return (
    <div className="grid min-h-dvh bg-night lg:grid-cols-[minmax(0,5fr)_minmax(0,6fr)]">
      {/* El mismo degradado del logo de BOSS: azul que vira a violeta hacia la esquina inferior */}
      <aside className="relative hidden overflow-hidden bg-linear-to-br from-night from-55% to-[#2a1791] p-10 text-white lg:flex lg:flex-col lg:justify-between">
        <Logo onDark large />
        <div className="relative max-w-md">
          <p className="font-display text-4xl leading-[1.1] font-semibold tracking-tight">{APP_TAGLINE}</p>
          <p className="mt-4 text-white/75">Requerimientos, avances con evidencias, riesgos y reportes de despliegue, en un solo lugar.</p>
        </div>
      </aside>
      <main className="flex items-center justify-center bg-canvas px-5 py-10 lg:rounded-l-[2rem]">
        <div className="w-full max-w-sm">
          <Logo className="mb-10 lg:hidden" />
          <h1 className="font-display text-3xl font-semibold tracking-tight">{title}</h1>
          <p className="mt-2 text-muted">{description}</p>
          <div className="mt-8">{children}</div>
          <p className="mt-6 text-sm text-muted">{footer}</p>
        </div>
      </main>
    </div>
  )
}
