import { Paperclip, X } from 'lucide-react'
import { useRef, useState, type FormEvent } from 'react'
import { toast } from 'sonner'
import { Button } from '@/components/ui/button'
import { FormField } from '@/components/ui/form-field'
import { Textarea } from '@/components/ui/input'
import { errorMessage } from '@/lib/api-error'
import { formatFileSize } from '@/lib/files'
import { useRequirementMutations } from '../hooks'
import { EVIDENCE_MAX_FILES, EVIDENCE_MAX_MB, EVIDENCE_TYPES } from '../types'

interface ProgressFormProps {
  requirementId: number
  /** Porcentaje actual del requerimiento: el formulario empieza desde ahí. */
  currentPercent: number
}

/** Formulario para registrar un avance: qué se hizo, en qué porcentaje queda y sus evidencias. */
export function ProgressForm({ requirementId, currentPercent }: ProgressFormProps) {
  const { addProgress } = useRequirementMutations()
  const [description, setDescription] = useState('')
  const [percent, setPercent] = useState(currentPercent)
  const [files, setFiles] = useState<File[]>([])
  const [error, setError] = useState<string>()
  const picker = useRef<HTMLInputElement>(null)

  const addFiles = (picked: File[]) => {
    const rejected = picked.find((file) => !EVIDENCE_TYPES.includes(file.type) || file.size > EVIDENCE_MAX_MB * 1024 * 1024)
    if (rejected) {
      toast.error(
        EVIDENCE_TYPES.includes(rejected.type)
          ? `"${rejected.name}" supera el máximo de ${EVIDENCE_MAX_MB} MB por archivo`
          : `"${rejected.name}" no es una imagen (PNG, JPG, WEBP, GIF) ni un video (MP4, WEBM, MOV)`,
      )
    }
    const accepted = picked.filter((file) => EVIDENCE_TYPES.includes(file.type) && file.size <= EVIDENCE_MAX_MB * 1024 * 1024)
    const next = [...files, ...accepted]
    if (next.length > EVIDENCE_MAX_FILES) toast.error(`Puedes adjuntar hasta ${EVIDENCE_MAX_FILES} archivos por avance`)
    setFiles(next.slice(0, EVIDENCE_MAX_FILES))
  }

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    if (description.trim() === '') {
      setError('Describe el avance')
      return
    }
    setError(undefined)
    try {
      await addProgress.mutateAsync({ id: requirementId, input: { description: description.trim(), percent, files } })
      toast.success('Avance registrado')
      setDescription('')
      setFiles([])
    } catch (caught) {
      toast.error(errorMessage(caught))
    }
  }

  return (
    <form onSubmit={submit} noValidate className="space-y-4 rounded-control bg-canvas p-4">
      <FormField label="Qué se avanzó" error={error}>
        <Textarea
          rows={3}
          maxLength={2000}
          value={description}
          onChange={(event) => setDescription(event.target.value)}
          placeholder="Qué quedó hecho en este avance y qué puede probar ya el cliente."
        />
      </FormField>

      <div>
        <label htmlFor="progress-percent" className="flex items-baseline justify-between text-sm font-medium">
          Avance del requerimiento
          <output htmlFor="progress-percent" className="tabular font-display text-xl font-semibold">
            {percent}%
          </output>
        </label>
        <input
          id="progress-percent"
          type="range"
          min={0}
          max={100}
          step={5}
          value={percent}
          onChange={(event) => setPercent(Number(event.target.value))}
          className="mt-2 w-full accent-brand-strong"
        />
      </div>

      {files.length > 0 && (
        <ul className="space-y-1.5">
          {files.map((file, index) => (
            <li key={`${file.name}-${index}`} className="flex items-center justify-between gap-3 rounded-control bg-surface py-1.5 pr-1.5 pl-3 text-sm">
              <span className="min-w-0 truncate">
                {file.name} <span className="text-muted">· {formatFileSize(file.size)}</span>
              </span>
              <Button variant="ghost" size="icon-sm" aria-label={`Quitar ${file.name}`} onClick={() => setFiles(files.filter((_, position) => position !== index))}>
                <X />
              </Button>
            </li>
          ))}
        </ul>
      )}

      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex flex-wrap items-center gap-x-3 gap-y-1">
          <input
            ref={picker}
            type="file"
            multiple
            accept={EVIDENCE_TYPES.join(',')}
            className="sr-only"
            aria-label="Elegir imágenes o videos"
            onChange={(event) => {
              addFiles(Array.from(event.target.files ?? []))
              event.target.value = ''
            }}
          />
          <Button variant="secondary" size="sm" disabled={files.length >= EVIDENCE_MAX_FILES} onClick={() => picker.current?.click()}>
            <Paperclip />
            Adjuntar imágenes o videos
          </Button>
          <span className="text-xs text-muted">
            Hasta {EVIDENCE_MAX_FILES} archivos de {EVIDENCE_MAX_MB} MB
          </span>
        </div>
        <Button type="submit" loading={addProgress.isPending}>
          Registrar avance
        </Button>
      </div>
    </form>
  )
}
