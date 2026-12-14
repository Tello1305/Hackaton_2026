import { ExternalLink } from 'lucide-react'
import { useState } from 'react'
import { Dialog } from '@/components/ui/dialog'
import { fileUrl, formatFileSize } from '@/lib/files'
import type { Evidence } from '../types'

/**
 * Imágenes y videos de un avance o de un pedido: las imágenes se amplían al pulsarlas y los videos se reproducen
 * en el sitio. Una evidencia puesta como enlace se muestra igual; si su dirección no es una imagen que el navegador
 * pueda cargar, queda como un enlace para abrirla en otra pestaña.
 */
export function EvidenceGallery({ evidences }: { evidences: Evidence[] }) {
  const [viewing, setViewing] = useState<Evidence | null>(null)
  const [broken, setBroken] = useState<string[]>([])
  if (evidences.length === 0) return null

  return (
    <>
      <ul className="mt-3 grid grid-cols-2 gap-2 sm:grid-cols-3">
        {evidences.map((evidence) => (
          <li key={evidence.id} className="overflow-hidden rounded-control bg-sunken ring-1 ring-line">
            {broken.includes(evidence.id) ? (
              <a href={fileUrl(evidence.url)} target="_blank" rel="noreferrer noopener" className="flex aspect-video w-full flex-col items-center justify-center gap-1.5 px-3 text-center text-sm font-medium text-brand-strong hover:underline">
                <ExternalLink className="size-5" aria-hidden />
                Abrir el enlace
              </a>
            ) : evidence.video ? (
              <video controls preload="metadata" src={fileUrl(evidence.url)} aria-label={`Video ${evidence.fileName}`} className="aspect-video w-full bg-night object-contain" />
            ) : (
              <button type="button" onClick={() => setViewing(evidence)} aria-label={`Ampliar la imagen ${evidence.fileName}`} className="block w-full">
                <img
                  src={fileUrl(evidence.url)}
                  alt={evidence.fileName}
                  loading="lazy"
                  referrerPolicy="no-referrer"
                  onError={() => evidence.external && setBroken((ids) => [...ids, evidence.id])}
                  className="aspect-video w-full object-cover transition-opacity hover:opacity-85"
                />
              </button>
            )}
            <p className="truncate px-2.5 py-1.5 text-xs text-muted" title={evidence.external ? evidence.url : evidence.fileName}>
              {evidence.fileName} · {evidence.external ? 'Enlace' : formatFileSize(evidence.size)}
            </p>
          </li>
        ))}
      </ul>

      <Dialog open={viewing !== null} onOpenChange={(open) => !open && setViewing(null)} title={viewing?.fileName ?? 'Imagen'} size="lg">
        {viewing && <img src={fileUrl(viewing.url)} alt={viewing.fileName} referrerPolicy="no-referrer" className="mb-4 max-h-[70dvh] w-full rounded-control object-contain" />}
      </Dialog>
    </>
  )
}
