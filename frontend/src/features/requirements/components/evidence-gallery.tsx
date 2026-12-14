import { useState } from 'react'
import { Dialog } from '@/components/ui/dialog'
import { fileUrl, formatFileSize } from '@/lib/files'
import type { Evidence } from '../types'

/**
 * Evidencias de un avance: las imágenes se amplían al pulsarlas y los videos se reproducen en el sitio.
 */
export function EvidenceGallery({ evidences }: { evidences: Evidence[] }) {
  const [viewing, setViewing] = useState<Evidence | null>(null)
  if (evidences.length === 0) return null

  return (
    <>
      <ul className="mt-3 grid grid-cols-2 gap-2 sm:grid-cols-3">
        {evidences.map((evidence) => (
          <li key={evidence.id} className="overflow-hidden rounded-control bg-sunken ring-1 ring-line">
            {evidence.video ? (
              <video controls preload="metadata" src={fileUrl(evidence.url)} aria-label={`Video ${evidence.fileName}`} className="aspect-video w-full bg-night object-contain" />
            ) : (
              <button type="button" onClick={() => setViewing(evidence)} aria-label={`Ampliar la imagen ${evidence.fileName}`} className="block w-full">
                <img src={fileUrl(evidence.url)} alt={evidence.fileName} loading="lazy" className="aspect-video w-full object-cover transition-opacity hover:opacity-85" />
              </button>
            )}
            <p className="truncate px-2.5 py-1.5 text-xs text-muted" title={evidence.fileName}>
              {evidence.fileName} · {formatFileSize(evidence.size)}
            </p>
          </li>
        ))}
      </ul>

      <Dialog open={viewing !== null} onOpenChange={(open) => !open && setViewing(null)} title={viewing?.fileName ?? 'Imagen'} size="lg">
        {viewing && <img src={fileUrl(viewing.url)} alt={viewing.fileName} className="mb-4 max-h-[70dvh] w-full rounded-control object-contain" />}
      </Dialog>
    </>
  )
}
