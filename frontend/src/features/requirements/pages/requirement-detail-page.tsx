import { ArrowLeft, CircleCheck, Lock, Pencil, Trash2 } from 'lucide-react'
import { useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import { toast } from 'sonner'
import { EmptyState } from '@/components/data/empty-state'
import { ErrorState } from '@/components/data/error-state'
import { Button } from '@/components/ui/button'
import { Card, CardHeader } from '@/components/ui/card'
import { ConfirmDialog } from '@/components/ui/confirm-dialog'
import { Progress } from '@/components/ui/progress'
import { Skeleton } from '@/components/ui/skeleton'
import { MULTI_PROJECT } from '@/config/app'
import { useAuth } from '@/features/auth/auth-context'
import { errorMessage } from '@/lib/api-error'
import { formatDate, formatDateTime } from '@/lib/format'
import { PriorityBadge, StatusBadge } from '../components/badges'
import { CloseDialog } from '../components/close-dialog'
import { ConformityHistory, ConformityRequest } from '../components/conformity'
import { ProgressForm } from '../components/progress-form'
import { RequestAttachments } from '../components/request-attachments'
import { RequirementFormDialog } from '../components/requirement-form-dialog'
import { ReviewDialog } from '../components/review-dialog'
import { RiskPanel } from '../components/risk-panel'
import { UpdateTimeline } from '../components/update-timeline'
import { useRequirement, useRequirementMutations } from '../hooks'
import type { ProgressUpdate } from '../types'

/** Un requerimiento completo: su avance, el historial con evidencias, sus riesgos y su cierre. */
export function RequirementDetailPage() {
  const id = Number(useParams().id)
  const { user, hasRole } = useAuth()
  const requirement = useRequirement(id)
  const [editing, setEditing] = useState(false)
  const [closing, setClosing] = useState(false)
  const [deleting, setDeleting] = useState(false)
  const [deletingUpdate, setDeletingUpdate] = useState<ProgressUpdate | null>(null)
  const [reviewing, setReviewing] = useState<'approve' | 'return' | null>(null)
  const navigate = useNavigate()
  const { remove, removeProgress } = useRequirementMutations()

  const backLink = (
    <Link to="/requerimientos" className="mb-4 inline-flex items-center gap-1.5 text-sm text-muted hover:text-ink">
      <ArrowLeft className="size-4" aria-hidden />
      Requerimientos
    </Link>
  )

  if (requirement.isPending) {
    return (
      <>
        {backLink}
        <div className="space-y-4" aria-busy="true" aria-label="Cargando requerimiento">
          <Skeleton className="h-10 w-2/3" />
          <Skeleton className="h-40 w-full" />
          <Skeleton className="h-64 w-full" />
        </div>
      </>
    )
  }
  if (requirement.isError) {
    return (
      <>
        {backLink}
        <Card>
          <ErrorState message={errorMessage(requirement.error)} onRetry={() => requirement.refetch()} />
        </Card>
      </>
    )
  }

  const data = requirement.data
  const isClosed = data.status === 'CLOSED'
  // El equipo (gerencia y equipo técnico) registra avances, riesgos y cierres. El backend también lo valida.
  const isTeam = hasRole('ADMIN', 'SUPERVISOR')
  const canEdit = !isClosed && (isTeam || data.createdBy.id === user?.id)
  const canManage = !isClosed && isTeam
  // La conformidad es del cliente; la gerencia puede registrarla en su nombre. Quien hizo el trabajo no lo aprueba.
  const canReview = hasRole('USER', 'ADMIN')
  // Borrar es solo para la gerencia, también si el requerimiento ya está cerrado
  const canDelete = hasRole('ADMIN')
  // Un avance o un riesgo suelto solo se borra mientras el requerimiento sigue abierto: al cerrarlo, su historial se conserva
  const canDeleteHistory = canDelete && !isClosed

  const confirmDeleteUpdate = async () => {
    if (!deletingUpdate) return
    try {
      await removeProgress.mutateAsync(deletingUpdate.id)
      toast.success('Avance eliminado')
      setDeletingUpdate(null)
    } catch (error) {
      toast.error(errorMessage(error))
    }
  }

  const confirmDelete = async () => {
    try {
      await remove.mutateAsync(data.id)
      toast.success(`Requerimiento ${data.code} eliminado`)
      navigate('/requerimientos')
    } catch (error) {
      toast.error(errorMessage(error))
    }
  }

  return (
    <>
      {backLink}

      <header className="mb-6 flex flex-wrap items-start justify-between gap-x-6 gap-y-4 lg:pr-72">
        <div className="min-w-0">
          <p className="text-sm text-muted">
            <span className="tabular">{data.code}</span>
            {MULTI_PROJECT && data.project && ` · ${data.project.name}`}
          </p>
          <h1 className="font-display text-3xl leading-tight font-semibold tracking-tight">{data.title}</h1>
          <div className="mt-3 flex flex-wrap items-center gap-2">
            <StatusBadge status={data.status} awaitingApproval={data.awaitingApproval} approved={data.approvedAt !== null} />
            <PriorityBadge priority={data.priority} />
            <span className="text-sm text-muted">
              Registrado por {data.createdBy.name} el {formatDate(data.createdAt)}
            </span>
          </div>
        </div>
        {(canEdit || canManage || canDelete) && (
          <div className="flex flex-wrap gap-2">
            {canEdit && (
              <Button variant="secondary" onClick={() => setEditing(true)}>
                <Pencil />
                Editar
              </Button>
            )}
            {canManage && (
              <Button onClick={() => setClosing(true)}>
                <CircleCheck />
                Cerrar requerimiento
              </Button>
            )}
            {canDelete && (
              <Button variant="ghost" onClick={() => setDeleting(true)}>
                <Trash2 />
                Eliminar
              </Button>
            )}
          </div>
        )}
      </header>

      {data.awaitingApproval && (
        <ConformityRequest requirement={data} canReview={canReview} onApprove={() => setReviewing('approve')} onReturn={() => setReviewing('return')} />
      )}

      <div className="grid items-start gap-5 lg:grid-cols-[minmax(0,1fr)_22rem]">
        <div className="space-y-5">
          <Card>
            <div className="flex flex-wrap items-end justify-between gap-4">
              <p>
                <span className="tabular font-display text-6xl leading-none font-semibold tracking-tight">{data.progress}%</span>
                <span className="ml-2 text-muted">de avance</span>
              </p>
              <p className="text-sm text-muted">
                {data.updates.length === 0
                  ? 'Sin avances registrados'
                  : `${data.updates.length} ${data.updates.length === 1 ? 'avance' : 'avances'} · último el ${formatDateTime(data.updates[0].createdAt)}`}
              </p>
            </div>
            <Progress value={data.progress} label={`Avance de ${data.code}`} className="mt-4 h-3" />
            {data.description && <p className="mt-5 max-w-prose whitespace-pre-line">{data.description}</p>}
          </Card>

          {(data.attachments.length > 0 || canEdit) && <RequestAttachments requirementId={data.id} attachments={data.attachments} canAdd={canEdit} />}

          <Card>
            <CardHeader title="Avances" description="Del más reciente al más antiguo." />
            {canManage && (
              <div className="mb-6">
                <ProgressForm key={data.updates.length} requirementId={data.id} currentPercent={data.progress} />
              </div>
            )}
            {data.updates.length === 0 ? (
              <EmptyState
                title="Todavía no hay avances"
                description={canManage ? 'Registra el primero con el formulario de arriba.' : 'Cuando el equipo registre un avance, aparecerá aquí con sus evidencias.'}
              />
            ) : (
              <UpdateTimeline updates={data.updates} onDelete={canDeleteHistory ? setDeletingUpdate : undefined} />
            )}
          </Card>
        </div>

        <div className="space-y-5">
          {isClosed && (
            <Card>
              <CardHeader title="Cierre" />
              <p className="flex items-center gap-2 text-sm">
                <Lock className="size-4 text-muted" aria-hidden />
                Cerrado{data.closedBy ? ` por ${data.closedBy.name}` : ''}
                {data.closedAt ? ` el ${formatDateTime(data.closedAt)}` : ''}
              </p>
              {data.closureNote && <p className="mt-3 whitespace-pre-line">{data.closureNote}</p>}
              <p className="mt-3 text-sm text-muted">Ya no admite avances, riesgos ni cambios. Su historial se conserva.</p>
            </Card>
          )}
          <ConformityHistory requirement={data} />
          <RiskPanel requirementId={data.id} risks={data.risks} canManage={canManage} canDelete={canDeleteHistory} />
        </div>
      </div>

      <RequirementFormDialog open={editing} onOpenChange={setEditing} requirement={data} />
      <CloseDialog open={closing} onOpenChange={setClosing} requirement={data} />
      <ReviewDialog mode={reviewing} onClose={() => setReviewing(null)} requirement={data} />
      <ConfirmDialog
        open={deleting}
        onOpenChange={setDeleting}
        title={`Eliminar ${data.code}`}
        description={`Se borrará "${data.title}" con sus ${data.updates.length} ${data.updates.length === 1 ? 'avance' : 'avances'}, sus evidencias y sus ${data.risks.length} ${data.risks.length === 1 ? 'riesgo' : 'riesgos'}. Esta acción no se puede deshacer.`}
        confirmLabel="Eliminar"
        destructive
        loading={remove.isPending}
        onConfirm={confirmDelete}
      />
      <ConfirmDialog
        open={deletingUpdate !== null}
        onOpenChange={(open) => !open && setDeletingUpdate(null)}
        title="Eliminar avance"
        description={`Se borrará el avance del ${deletingUpdate?.percent ?? 0}% con sus evidencias, y el requerimiento volverá al porcentaje del avance anterior. Esta acción no se puede deshacer.`}
        confirmLabel="Eliminar avance"
        destructive
        loading={removeProgress.isPending}
        onConfirm={confirmDeleteUpdate}
      />
    </>
  )
}
