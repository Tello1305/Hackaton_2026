import type { ComponentProps, ReactNode } from 'react'
import { cn } from '@/lib/utils'

/** Tarjeta: el contenedor básico de cada bloque de una pantalla. */
export function Card({ className, ...props }: ComponentProps<'section'>) {
  return <section className={cn('rounded-card bg-surface p-5', className)} {...props} />
}

interface CardHeaderProps {
  title: string
  description?: string
  /** Controles a la derecha del título (filtros, botones). */
  actions?: ReactNode
  className?: string
}

/** Título de la tarjeta con acciones opcionales a la derecha. */
export function CardHeader({ title, description, actions, className }: CardHeaderProps) {
  return (
    <header className={cn('mb-4 flex flex-wrap items-center justify-between gap-x-4 gap-y-2', className)}>
      <div className="min-w-0">
        <h2 className="font-display text-lg leading-tight font-semibold">{title}</h2>
        {description && <p className="mt-0.5 text-sm text-muted">{description}</p>}
      </div>
      {actions && <div className="flex flex-wrap items-center gap-2">{actions}</div>}
    </header>
  )
}
