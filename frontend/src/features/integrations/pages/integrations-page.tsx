import { PageHeader } from '@/components/layout/page-header'
import { Alert } from '@/components/ui/alert'
import { CATEGORY_LABELS, INTEGRATIONS, type IntegrationCategory } from '../catalog'
import { GithubSetupPreview } from '../components/github-setup-preview'
import { IntegrationCard } from '../components/integration-card'

const CATEGORIES: IntegrationCategory[] = ['code', 'notifications']

/**
 * Integraciones: conectar BOSS con las herramientas del equipo.
 * Hoy es una vista previa del diseño: nada se conecta todavía (ver features/integrations/catalog.ts).
 */
export function IntegrationsPage() {
  return (
    <>
      <PageHeader title="Integraciones" description="Conecta BOSS con las herramientas donde ya trabaja el equipo, para que los avances se registren solos." />

      <Alert tone="info" title="En preparación" className="mb-6">
        Estas conexiones están diseñadas y llegan en las próximas versiones. Aquí ves cómo funcionarán; todavía no se puede activar ninguna.
      </Alert>

      <div className="space-y-10">
        <GithubSetupPreview />

        {CATEGORIES.map((category) => {
          // GitHub ya tiene su vista previa arriba
          const items = INTEGRATIONS.filter((integration) => integration.category === category && integration.id !== 'github')
          return (
            <section key={category} aria-labelledby={`integrations-${category}`}>
              <h2 id={`integrations-${category}`} className="font-display text-xl font-semibold">
                {CATEGORY_LABELS[category].title}
              </h2>
              <p className="mt-1 mb-4 max-w-3xl text-sm text-muted">{CATEGORY_LABELS[category].description}</p>
              <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3">
                {items.map((integration) => (
                  <IntegrationCard key={integration.id} integration={integration} />
                ))}
              </div>
            </section>
          )
        })}
      </div>
    </>
  )
}
