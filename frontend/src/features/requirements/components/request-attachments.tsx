import { useState } from 'react'
import { toast } from 'sonner'
import { Button } from '@/components/ui/button'
import { Card, CardHeader } from '@/components/ui/card'
import { errorMessage } from '@/lib/api-error'
import { useRequirementMutations } from '../hooks'
import type { Evidence } from '../types'
import { EvidenceGallery } from './evidence-gallery'
import { FilePicker } from './file-picker'

/** Lo que adjuntó quien pidió el requerimiento (cómo estaba antes). Quien lo registró y el equipo pueden añadir más. */
export function RequestAttachments({ requirementId, attachments, canAdd }: { requirementId: number; attachments: Evidence[]; canAdd: boolean }) {
  const { addAttachments } = useRequirementMutations()
  const [files, setFiles] = useState<File[]>([])

  const upload = async () => {
    try {
      await addAttachments.mutateAsync({ id: requirementId, files })
      toast.success(files.length === 1 ? 'Adjunto guardado' : 'Adjuntos guardados')
      setFiles([])
    } catch (error) {
      toast.error(errorMessage(error))
    }
  }

  return (
    <Card>
      <CardHeader title="Adjuntos del pedido" description="Imágenes y videos de cómo estaba antes, enviados con el pedido." />
      {attachments.length === 0 && <p className="text-sm text-muted">Todavía no hay adjuntos.</p>}
      <EvidenceGallery evidences={attachments} />
      {canAdd && (
        <div className="mt-4 flex flex-wrap items-end justify-between gap-3">
          <FilePicker files={files} onChange={setFiles} label="Añadir imágenes o videos" />
          {files.length > 0 && (
            <Button onClick={upload} loading={addAttachments.isPending}>
              Subir {files.length} {files.length === 1 ? 'adjunto' : 'adjuntos'}
            </Button>
          )}
        </div>
      )}
    </Card>
  )
}
