import { FolderKanban, Pencil, Plus, ShieldAlert } from 'lucide-react'
import { useState } from 'react'
import { Link } from 'react-router'
import { EmptyState } from '@/components/data/empty-state'
import { ErrorState } from '@/components/data/error-state'
import { PageHeader } from '@/components/layout/page-header'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card } from '@/components/ui/card'
import { Progress } from '@/components/ui/progress'
import { Skeleton } from '@/components/ui/skeleton'
import { useAuth } from '@/features/auth/auth-context'
import { errorMessage } from '@/lib/api-error'
import { formatRelative } from '@/lib/format'
import { ProjectFormDialog } from '../components/project-form-dialog'
import { useProjectOverviews, useProjects } from '../hooks'
import type { Project, ProjectOverview } from '../types'

/**
 * Pantalla de inicio: los proyectos que la persona puede ver, cada uno con cómo va.
 * La gerencia crea y edita proyectos y decide quiénes son sus miembros.
 */
export function ProjectsPage() {
  const { hasRole } = useAuth()
  // Solo la gerencia gestiona proyectos (el backend también lo valida)
  const canManage = hasRole('ADMIN')
  const projects = useProjects()
  const overviews = useProjectOverviews()
  const [formOpen, setFormOpen] = useState(false)
  const [editing, setEditing] = useState<Project | undefined>()

  const openCreate = () => {
    setEditing(undefined)
    setFormOpen(true)
  }
  const figuresOf = (projectId: number) => overviews.data?.find((overview) => overview.project?.id === projectId)

  return (
    <>
      <PageHeader
        title="Proyectos"
        description="Cada proyecto con sus requerimientos, su avance y sus riesgos. Solo ves los proyectos en los que participas."
        actions={
          canManage && (
            <Button onClick={openCreate}>
              <Plus />
              Nuevo proyecto
            </Button>
          )
        }
      />

      {projects.isError ? (
        <Card>
          <ErrorState message={errorMessage(projects.error)} onRetry={() => projects.refetch()} />
        </Card>
      ) : projects.isPending ? (
        <div className="grid gap-5 md:grid-cols-2 xl:grid-cols-3" aria-busy="true" aria-label="Cargando proyectos">
          <Skeleton className="h-56 w-full" />
          <Skeleton className="h-56 w-full" />
        </div>
      ) : projects.data.length === 0 ? (
        <Card>
          <EmptyState
            icon={FolderKanban}
            title={canManage ? 'Todavía no hay proyectos' : 'Todavía no participas en ningún proyecto'}
            description={
              canManage
                ? 'Crea el primero y elige a sus miembros: el cliente y el equipo técnico que trabajarán en él.'
                : 'Pide a la gerencia que te añada como miembro del proyecto que te corresponde.'
            }
            action={canManage ? <Button onClick={openCreate}>Nuevo proyecto</Button> : undefined}
          />
        </Card>
      ) : (
        <ul className="grid gap-5 md:grid-cols-2 xl:grid-cols-3">
          {projects.data.map((project) => (
            <li key={project.id}>
              <ProjectCard
                project={project}
                figures={figuresOf(project.id)}
                onEdit={
                  canManage
                    ? () => {
                        setEditing(project)
                        setFormOpen(true)
                      }
                    : undefined
                }
              />
            </li>
          ))}
        </ul>
      )}

      <ProjectFormDialog open={formOpen} onOpenChange={setFormOpen} project={editing} />
    </>
  )
}

interface ProjectCardProps {
  project: Project
  /** Las cifras del proyecto. No llegan si todavía no tiene requerimientos. */
  figures?: ProjectOverview
  onEdit?: () => void
}

function ProjectCard({ project, figures, onEdit }: ProjectCardProps) {
  const total = figures?.total ?? 0
  const stale = figures?.withoutRecentActivity.length ?? 0

  return (
    <Card className="flex h-full flex-col">
      <div className="flex items-start justify-between gap-3">
        <div className="min-w-0">
          <h2 className="truncate font-display text-xl leading-tight font-semibold">{project.name}</h2>
          <p className="mt-0.5 truncate text-sm text-muted">{project.client ? `Cliente: ${project.client}` : 'Sin cliente indicado'}</p>
        </div>
        <div className="flex shrink-0 items-center gap-1">
          {project.status === 'ARCHIVED' && <Badge tone="neutral">Archivado</Badge>}
          {onEdit && (
            <Button variant="ghost" size="icon-sm" aria-label={`Editar el proyecto ${project.name}`} onClick={onEdit}>
              <Pencil />
            </Button>
          )}
        </div>
      </div>

      {total === 0 ? (
        <p className="mt-6 flex-1 text-sm text-muted">Todavía no tiene requerimientos.</p>
      ) : (
        <div className="mt-5 flex-1">
          <div className="flex items-baseline justify-between gap-3">
            <p>
              <span className="tabular font-display text-4xl leading-none font-semibold">{figures?.averageProgressOfOpen}%</span>
              <span className="ml-2 text-sm text-muted">de avance en lo abierto</span>
            </p>
          </div>
          <Progress value={figures?.averageProgressOfOpen ?? 0} label={`Avance de ${project.name}`} className="mt-3" />

          <dl className="mt-5 grid grid-cols-3 gap-3 text-sm">
            <div>
              <dd className="tabular font-display text-xl font-semibold">{figures?.pending}</dd>
              <dt className="text-muted">{figures?.pending === 1 ? 'Pendiente' : 'Pendientes'}</dt>
            </div>
            <div>
              <dd className="tabular font-display text-xl font-semibold">{figures?.inProgress}</dd>
              <dt className="text-muted">En progreso</dt>
            </div>
            <div>
              <dd className="tabular font-display text-xl font-semibold">{figures?.closed}</dd>
              <dt className="text-muted">{figures?.closed === 1 ? 'Cerrado' : 'Cerrados'}</dt>
            </div>
          </dl>

          {((figures?.openRisks ?? 0) > 0 || stale > 0) && (
            <p className="mt-4 flex items-start gap-1.5 text-sm text-warning">
              <ShieldAlert className="mt-0.5 size-4 shrink-0" aria-hidden />
              <span className="text-ink">
                {[
                  (figures?.openRisks ?? 0) > 0 && `${figures?.openRisks} ${figures?.openRisks === 1 ? 'riesgo abierto' : 'riesgos abiertos'}`,
                  stale > 0 && `${stale} sin actividad en ${figures?.daysWithoutActivity} días`,
                ]
                  .filter(Boolean)
                  .join(' · ')}
              </span>
            </p>
          )}
        </div>
      )}

      <div className="mt-5 flex items-center justify-between gap-3 border-t border-line pt-4 text-sm">
        <span className="text-muted">
          {project.members.length} {project.members.length === 1 ? 'miembro' : 'miembros'}
          {figures?.lastActivityAt && ` · actividad ${formatRelative(figures.lastActivityAt)}`}
        </span>
        <Link to={`/requerimientos?proyecto=${project.id}`} className="shrink-0 font-medium text-brand-strong underline-offset-4 hover:underline">
          Ver requerimientos
        </Link>
      </div>
    </Card>
  )
}
