import { BadgeCheck, Hourglass, Undo2 } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Card, CardHeader } from '@/components/ui/card'
import { formatDateTime } from '@/lib/format'
import type { RequirementDetail } from '../types'

interface ConformityRequestProps {
  requirement: RequirementDetail
  /** true si quien mira puede responder: el cliente, o la gerencia en su nombre. */
  canReview: boolean
  onApprove: () => void
  onReturn: () => void
}

/**
 * Aviso que encabeza un requerimiento cerrado mientras falta la respuesta del cliente.
 * A quien puede responder le ofrece las dos salidas; a los demás les dice qué se está esperando.
 */
export function ConformityRequest({ requirement, canReview, onApprove, onReturn }: ConformityRequestProps) {
  return (
    <section
      aria-label="Conformidad del cliente"
      className="mb-5 flex flex-wrap items-center justify-between gap-x-8 gap-y-4 rounded-card bg-brand-soft px-5 py-4"
    >
      <div className="flex min-w-0 items-start gap-3">
        <Hourglass className="mt-1 size-5 shrink-0 text-brand-strong" aria-hidden />
        <div>
          <p className="font-display text-lg font-semibold">
            {canReview ? 'Este requerimiento espera tu conformidad' : 'Esperando la conformidad del cliente'}
          </p>
          <p className="mt-0.5 max-w-prose text-sm text-muted">
            {requirement.closedBy ? `${requirement.closedBy.name} lo dio por terminado` : 'El equipo lo dio por terminado'}
            {requirement.closedAt ? ` el ${formatDateTime(requirement.closedAt)}` : ''}.{' '}
            {canReview
              ? 'Revisa los avances y sus evidencias. Si cumple lo pedido, da tu conformidad; si falta algo, devuélvelo.'
              : 'Cuando el cliente responda, aparecerá aquí.'}
          </p>
        </div>
      </div>
      {canReview && (
        <div className="flex flex-wrap gap-2">
          <Button onClick={onApprove}>
            <BadgeCheck />
            Dar conformidad
          </Button>
          <Button variant="secondary" onClick={onReturn}>
            <Undo2 />
            Devolver al equipo
          </Button>
        </div>
      )}
    </section>
  )
}

/** Historial de respuestas del cliente: cada conformidad y cada devolución, con su autor, su fecha y su texto. */
export function ConformityHistory({ requirement }: { requirement: RequirementDetail }) {
  if (requirement.reviews.length === 0) return null
  return (
    <Card>
      <CardHeader title="Conformidad del cliente" />
      <ul className="divide-y divide-line">
        {requirement.reviews.map((review) => {
          const approved = review.decision === 'APPROVED'
          const Icon = approved ? BadgeCheck : Undo2
          return (
            <li key={review.id} className="py-3 first:pt-0 last:pb-0">
              <p className="flex items-start gap-2 text-sm">
                <Icon className={`mt-0.5 size-4 shrink-0 ${approved ? 'text-success' : 'text-warning'}`} aria-hidden />
                <span>
                  <span className="font-medium">{approved ? 'Conforme' : 'Devuelto al equipo'}</span>
                  <span className="text-muted">
                    {' '}
                    por {review.author.name} el {formatDateTime(review.createdAt)}
                  </span>
                </span>
              </p>
              {review.comment && <p className="mt-1.5 pl-6 whitespace-pre-line">{review.comment}</p>}
            </li>
          )
        })}
      </ul>
    </Card>
  )
}
