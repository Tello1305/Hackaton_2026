import { GitCommitHorizontal, GitMerge, Lock, Rocket } from 'lucide-react'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { FormField } from '@/components/ui/form-field'
import { Input } from '@/components/ui/input'
import { Switch } from '@/components/ui/switch'
import { GithubLogo } from './github-logo'
import { SoonBadge } from './soon-badge'

/** Lo que hará GitHub por su cuenta, una vez conectado. Cada regla se podrá encender o apagar. */
const AUTOMATIONS = [
  {
    icon: GitMerge,
    title: 'Pull request fusionado → avance',
    detail: 'Si el título o la descripción mencionan un código (por ejemplo REQ-012), se registra un avance con el enlace al PR como evidencia.',
    on: true,
  },
  {
    icon: Rocket,
    title: 'Release publicado → despliegue',
    detail: 'Cada release en la rama de producción queda como despliegue del proyecto y puede generar el reporte de avance.',
    on: true,
  },
  {
    icon: GitCommitHorizontal,
    title: 'Commits en el historial',
    detail: 'Los commits que mencionan un requerimiento aparecen en su línea de tiempo, sin cambiar el porcentaje.',
    on: false,
  },
]

const STEPS = [
  { title: 'Instalar la app de BOSS en GitHub', detail: 'En la organización o cuenta del repositorio. Solo pide permiso de lectura.' },
  { title: 'Elegir repositorio y rama', detail: 'Uno o varios repositorios por proyecto; la rama de producción marca los despliegues.' },
  { title: 'Mencionar el código en el PR', detail: '"REQ-012: valida el RUC del proveedor". BOSS hace el resto.' },
]

/**
 * Vista previa de la configuración de GitHub.
 * Todo está bloqueado: muestra cómo será la pantalla cuando la integración esté lista, sin guardar ni conectar nada.
 */
export function GithubSetupPreview() {
  return (
    <section aria-labelledby="github-setup-title" className="overflow-hidden rounded-card bg-surface ring-1 ring-line ring-inset">
      {/* Cabecera oscura, con la marca */}
      <div className="flex flex-wrap items-center justify-between gap-4 bg-night px-6 py-5 text-white">
        <div className="flex items-center gap-4">
          <span className="flex size-12 items-center justify-center rounded-2xl bg-white text-[#181717]">
            <GithubLogo className="size-7" />
          </span>
          <div>
            <h2 id="github-setup-title" className="font-display text-xl leading-tight font-semibold">
              GitHub
            </h2>
            <p className="text-sm text-white/75">Del commit al avance, sin escribirlo dos veces</p>
          </div>
        </div>
        <div className="flex items-center gap-3">
          <SoonBadge />
          <Button variant="secondary" disabled title="Disponible próximamente">
            <GithubLogo className="size-4" />
            Conectar con GitHub
          </Button>
        </div>
      </div>

      <div className="grid gap-6 p-6 lg:grid-cols-[1.1fr_1fr]">
        {/* Configuración (bloqueada) */}
        <div className="space-y-6">
          <fieldset disabled className="space-y-4" aria-describedby="github-locked">
            <legend className="mb-3 flex items-center gap-2 font-display text-base font-semibold">
              Repositorio
              <Lock className="size-3.5 text-muted" aria-hidden />
            </legend>
            <div className="grid gap-4 sm:grid-cols-2">
              <FormField label="Repositorio" hint="Organización / nombre">
                <Input placeholder="waytech/boss-app" />
              </FormField>
              <FormField label="Rama de producción" hint="Sus releases cuentan como despliegue">
                <Input placeholder="main" />
              </FormField>
            </div>
            <FormField label="Prefijo de los códigos" hint="Cómo se reconoce un requerimiento en el texto del PR o del commit">
              <Input placeholder="REQ-" />
            </FormField>
          </fieldset>

          <div>
            <h3 className="mb-3 font-display text-base font-semibold">Automatizaciones</h3>
            <ul className="divide-y divide-line rounded-control bg-raised ring-1 ring-line ring-inset">
              {AUTOMATIONS.map(({ icon: Icon, title, detail, on }) => (
                <li key={title} className="flex items-start gap-3 p-4">
                  <Icon className="mt-0.5 size-4 shrink-0 text-brand-strong" aria-hidden />
                  <div className="min-w-0 flex-1">
                    <p className="text-sm font-medium">{title}</p>
                    <p className="mt-0.5 text-sm text-muted">{detail}</p>
                  </div>
                  <Switch checked={on} disabled aria-label={title} />
                </li>
              ))}
            </ul>
          </div>
          <p id="github-locked" className="flex items-center gap-2 text-sm text-muted">
            <Lock className="size-3.5" aria-hidden />
            Vista previa: la configuración se habilita cuando la integración esté disponible.
          </p>
        </div>

        {/* Cómo funcionará + ejemplo del resultado */}
        <div className="space-y-6">
          <div>
            <h3 className="mb-3 font-display text-base font-semibold">Cómo funcionará</h3>
            <ol className="space-y-3">
              {STEPS.map((step, index) => (
                <li key={step.title} className="flex gap-3">
                  <span className="tabular flex size-7 shrink-0 items-center justify-center rounded-full bg-brand-soft text-sm font-semibold text-brand-strong">{index + 1}</span>
                  <div>
                    <p className="text-sm font-medium">{step.title}</p>
                    <p className="text-sm text-muted">{step.detail}</p>
                  </div>
                </li>
              ))}
            </ol>
          </div>

          <div>
            <h3 className="mb-3 font-display text-base font-semibold">Así se verá en el historial</h3>
            <div className="rounded-control bg-raised p-4 ring-1 ring-line ring-inset" aria-label="Ejemplo de un avance registrado desde GitHub">
              <div className="flex items-start gap-3">
                <span className="flex size-9 shrink-0 items-center justify-center rounded-full bg-[#181717] text-white">
                  <GithubLogo className="size-4" />
                </span>
                <div className="min-w-0 flex-1">
                  <div className="flex flex-wrap items-center gap-2">
                    <span className="text-sm font-medium">REQ-012 · Validación del RUC</span>
                    <Badge tone="brand">80 %</Badge>
                  </div>
                  <p className="mt-1 text-sm text-muted">
                    Pull request <span className="font-medium text-ink">#42</span> fusionado en <span className="font-mono text-xs">main</span> por Ana Torres
                  </p>
                  <div className="mt-3 flex flex-wrap gap-2 text-xs">
                    <span className="inline-flex items-center gap-1 rounded-full bg-canvas px-2.5 py-1 ring-1 ring-line ring-inset">
                      <GitMerge className="size-3" aria-hidden />3 commits
                    </span>
                    <span className="inline-flex items-center gap-1 rounded-full bg-canvas px-2.5 py-1 ring-1 ring-line ring-inset">
                      <Rocket className="size-3" aria-hidden />
                      Incluido en v1.4.0
                    </span>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </section>
  )
}
