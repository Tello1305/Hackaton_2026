import { Check } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { cn } from '@/lib/utils'
import type { Integration } from '../catalog'
import { GithubLogo } from './github-logo'
import { SoonBadge } from './soon-badge'

/** Tarjeta de una integración del catálogo. Mientras esté en preparación, su botón queda bloqueado. */
export function IntegrationCard({ integration, className }: { integration: Integration; className?: string }) {
  const Icon = integration.icon
  const soon = integration.status === 'soon'

  return (
    <article className={cn('flex flex-col rounded-card bg-raised p-5 ring-1 ring-line ring-inset', className)}>
      <div className="flex items-start justify-between gap-3">
        <span className="flex size-11 items-center justify-center rounded-xl bg-canvas text-ink ring-1 ring-line ring-inset">
          {integration.id === 'github' ? <GithubLogo className="size-6" /> : <Icon className="size-5" aria-hidden />}
        </span>
        {soon && <SoonBadge />}
      </div>
      <h3 className="mt-4 font-display text-lg leading-tight font-semibold">{integration.name}</h3>
      <p className="mt-1 flex-1 text-sm text-muted">{integration.description}</p>
      <ul className="mt-4 space-y-1.5">
        {integration.highlights.map((highlight) => (
          <li key={highlight} className="flex items-center gap-2 text-sm">
            <Check className="size-3.5 shrink-0 text-success" aria-hidden />
            {highlight}
          </li>
        ))}
      </ul>
      <Button variant="secondary" size="sm" className="mt-5 self-start" disabled={soon} title={soon ? 'Disponible próximamente' : undefined}>
        {soon ? 'Próximamente' : 'Configurar'}
      </Button>
    </article>
  )
}
