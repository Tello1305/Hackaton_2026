import { Trash2 } from 'lucide-react'
import { Link } from 'react-router'
import { Avatar } from '@/components/ui/avatar'
import { Button } from '@/components/ui/button'
import { MULTI_PROJECT } from '@/config/app'
import { formatDateTime } from '@/lib/format'
import type { ProgressUpdate } from '../types'
import { EvidenceGallery } from './evidence-gallery'

interface UpdateTimelineProps {
  /** Avances del más reciente al más antiguo. */
  updates: ProgressUpdate[]
  /** true en el seguimiento general: cada avance muestra a qué requerimiento pertenece. */
  showRequirement?: boolean
  /** Si se pasa, cada avance muestra "Eliminar" y avisa aquí cuál se eligió (solo la gerencia). */
  onDelete?: (update: ProgressUpdate) => void
}

/** Historial de avances, uno debajo de otro, cada uno con su porcentaje y sus evidencias. */
export function UpdateTimeline({ updates, showRequirement, onDelete }: UpdateTimelineProps) {
  return (
    <ol className="space-y-6">
      {updates.map((update, index) => {
        // Dentro de un mismo requerimiento, el avance siguiente de la lista es el anterior en el tiempo
        const previous = showRequirement ? undefined : updates[index + 1]
        return (
          <li key={update.id} className="flex gap-3">
            <Avatar name={update.author.name} />
            <div className="min-w-0 flex-1">
              <div className="flex flex-wrap items-baseline justify-between gap-x-4 gap-y-1">
                <p className="text-sm">
                  <span className="font-medium">{update.author.name}</span>{' '}
                  <time dateTime={update.createdAt} className="text-muted">
                    {formatDateTime(update.createdAt)}
                  </time>
                </p>
                <p className="tabular text-sm text-muted">
                  {previous && previous.percent !== update.percent && <span>de {previous.percent}% a </span>}
                  <span className="font-display text-lg font-semibold text-ink">{update.percent}%</span>
                </p>
              </div>
              {showRequirement && (
                <Link to={`/requerimientos/${update.requirementId}`} className="mt-0.5 inline-block text-sm text-brand-strong underline-offset-4 hover:underline">
                  <span className="tabular font-medium">{update.requirementCode}</span> {update.requirementTitle}
                  {MULTI_PROJECT && update.projectName && <span className="text-muted"> ({update.projectName})</span>}
                </Link>
              )}
              <p className="mt-1.5 max-w-prose whitespace-pre-line">{update.description}</p>
              <EvidenceGallery evidences={update.evidences} />
              {onDelete && (
                <Button variant="link" size="sm" className="mt-2 text-danger" onClick={() => onDelete(update)}>
                  <Trash2 />
                  Eliminar avance
                </Button>
              )}
            </div>
          </li>
        )
      })}
    </ol>
  )
}
