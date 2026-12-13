import { Compass } from 'lucide-react'
import { Link } from 'react-router'
import { Button } from '@/components/ui/button'

export function NotFoundPage() {
  return (
    <div className="flex min-h-[60dvh] flex-col items-center justify-center px-6 text-center">
      <span className="flex size-14 items-center justify-center rounded-full bg-sunken text-muted">
        <Compass className="size-6" aria-hidden />
      </span>
      <h1 className="mt-5 font-display text-2xl font-semibold">Esta página no existe</h1>
      <p className="mt-2 max-w-md text-muted">Puede que el enlace esté mal escrito o que la página se haya movido.</p>
      <Button asChild className="mt-6">
        <Link to="/">Volver al panel</Link>
      </Button>
    </div>
  )
}
