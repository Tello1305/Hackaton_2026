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

/** Marco de las pantallas sin sesión (login y registro): panel oscuro de marca + formulario. */
export function AuthLayout({ title, description, children, footer }: AuthLayoutProps) {
  return (
    <div className="grid min-h-dvh bg-night lg:grid-cols-[minmax(0,5fr)_minmax(0,6fr)]">
      <aside className="relative hidden overflow-hidden p-10 text-white lg:flex lg:flex-col lg:justify-between">
        <Logo onDark />
        <svg viewBox="0 0 400 400" className="pointer-events-none absolute top-1/2 -right-44 w-[30rem] -translate-y-[60%]" aria-hidden>
          <circle cx="200" cy="200" r="150" fill="none" stroke="var(--color-brand)" strokeWidth="70" strokeDasharray="118 39" />
        </svg>
        <p className="relative max-w-sm font-display text-4xl leading-[1.1] font-semibold tracking-tight">{APP_TAGLINE}</p>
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
