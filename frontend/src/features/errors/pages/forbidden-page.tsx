import { ShieldX } from 'lucide-react'
import { Link } from 'react-router'
import { Button } from '@/components/ui/button'

/** Se muestra cuando la persona tiene sesión pero su rol no puede ver la pantalla. */
export function ForbiddenPage() {
  return (
    <div className="flex min-h-[60dvh] flex-col items-center justify-center px-6 text-center">
      <span className="flex size-14 items-center justify-center rounded-full bg-danger-soft text-danger">
        <ShieldX className="size-6" aria-hidden />
      </span>
      <h1 className="mt-5 font-display text-2xl font-semibold">Tu rol no tiene acceso a esta pantalla</h1>
      <p className="mt-2 max-w-md text-muted">Si necesitas entrar, pide a un administrador que cambie tu rol.</p>
      <Button asChild className="mt-6">
        <Link to="/">Volver al panel</Link>
      </Button>
    </div>
  )
}
