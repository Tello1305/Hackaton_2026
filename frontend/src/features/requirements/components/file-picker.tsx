import { Paperclip, X } from 'lucide-react'
import { useRef } from 'react'
import { toast } from 'sonner'
import { Button } from '@/components/ui/button'
import { formatFileSize } from '@/lib/files'
import { EVIDENCE_MAX_FILES, EVIDENCE_MAX_MB, EVIDENCE_TYPES } from '../types'

interface FilePickerProps {
  files: File[]
  onChange: (files: File[]) => void
  /** Texto del botón. */
  label?: string
}

/**
 * Elegir imágenes y videos antes de enviarlos: muestra la lista de lo elegido y deja quitar cada archivo.
 * Rechaza lo que no es imagen o video, lo que pesa demasiado y lo que pasa del máximo de archivos.
 */
export function FilePicker({ files, onChange, label = 'Adjuntar imágenes o videos' }: FilePickerProps) {
  const picker = useRef<HTMLInputElement>(null)

  const addFiles = (picked: File[]) => {
    const fits = (file: File) => EVIDENCE_TYPES.includes(file.type) && file.size <= EVIDENCE_MAX_MB * 1024 * 1024
    const rejected = picked.find((file) => !fits(file))
    if (rejected) {
      toast.error(
        EVIDENCE_TYPES.includes(rejected.type)
          ? `"${rejected.name}" supera el máximo de ${EVIDENCE_MAX_MB} MB por archivo`
          : `"${rejected.name}" no es una imagen (PNG, JPG, WEBP, GIF) ni un video (MP4, WEBM, MOV)`,
      )
    }
    const next = [...files, ...picked.filter(fits)]
    if (next.length > EVIDENCE_MAX_FILES) toast.error(`Puedes adjuntar hasta ${EVIDENCE_MAX_FILES} archivos`)
    onChange(next.slice(0, EVIDENCE_MAX_FILES))
  }

  return (
    <div className="space-y-2">
      {files.length > 0 && (
        <ul className="space-y-1.5">
          {files.map((file, index) => (
            <li key={`${file.name}-${index}`} className="flex items-center justify-between gap-3 rounded-control bg-surface py-1.5 pr-1.5 pl-3 text-sm ring-1 ring-line">
              <span className="min-w-0 truncate">
                {file.name} <span className="text-muted">· {formatFileSize(file.size)}</span>
              </span>
              <Button variant="ghost" size="icon-sm" aria-label={`Quitar ${file.name}`} onClick={() => onChange(files.filter((_, position) => position !== index))}>
                <X />
              </Button>
            </li>
          ))}
        </ul>
      )}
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
          {label}
        </Button>
        <span className="text-xs text-muted">
          Hasta {EVIDENCE_MAX_FILES} archivos de {EVIDENCE_MAX_MB} MB
        </span>
      </div>
    </div>
  )
}
