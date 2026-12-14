import type { ReactNode } from 'react'

interface PageHeaderProps {
  title: string
  description?: string
  /** Botones o filtros de la pantalla, a la derecha. */
  actions?: ReactNode
}

/**
 * Encabezado de cada pantalla: título grande, descripción y acciones.
 *   <PageHeader title="Usuarios" description="Quién puede entrar al sistema" actions={<Button>Nuevo usuario</Button>} />
 */
export function PageHeader({ title, description, actions }: PageHeaderProps) {
  return (
    <header className="mb-6">
      {/* En pantallas grandes se reserva espacio a la derecha para el menú de la cuenta */}
      <h1 className="flex min-h-11 items-center font-display text-3xl font-semibold tracking-tight lg:pr-72">{title}</h1>
      <div className="mt-4 flex flex-wrap items-center justify-between gap-x-6 gap-y-3 border-t border-line pt-4">
        <p className="max-w-2xl text-muted">{description}</p>
        {actions && <div className="flex flex-wrap items-center gap-2">{actions}</div>}
      </div>
    </header>
  )
}
