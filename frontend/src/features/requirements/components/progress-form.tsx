import { Link2, X } from 'lucide-react'
import { useState, type FormEvent } from 'react'
import { toast } from 'sonner'
import { Button } from '@/components/ui/button'
import { FormField } from '@/components/ui/form-field'
import { Input, Textarea } from '@/components/ui/input'
import { errorMessage } from '@/lib/api-error'
import { useRequirementMutations } from '../hooks'
import { EVIDENCE_MAX_LINKS } from '../types'
import { FilePicker } from './file-picker'

interface ProgressFormProps {
  requirementId: number
  /** Porcentaje actual del requerimiento: el formulario empieza desde ahí. */
  currentPercent: number
}

/** Formulario para registrar un avance: qué se hizo, en qué porcentaje queda y sus evidencias (archivos o enlaces). */
export function ProgressForm({ requirementId, currentPercent }: ProgressFormProps) {
  const { addProgress } = useRequirementMutations()
  const [description, setDescription] = useState('')
  const [percent, setPercent] = useState(currentPercent)
  const [files, setFiles] = useState<File[]>([])
  const [links, setLinks] = useState<string[]>([])
  const [link, setLink] = useState('')
  const [error, setError] = useState<string>()
  const [linkError, setLinkError] = useState<string>()

  /** Devuelve la lista con el enlace escrito ya añadido, o undefined si lo escrito no es un enlace. */
  const withTypedLink = () => {
    const typed = link.trim()
    if (typed === '') return links
    if (!/^https?:\/\/\S+\.\S+/i.test(typed)) {
      setLinkError('Pega la dirección completa, empezando por http:// o https://')
      return undefined
    }
    if (links.length >= EVIDENCE_MAX_LINKS) {
      setLinkError(`Puedes poner hasta ${EVIDENCE_MAX_LINKS} enlaces por avance`)
      return undefined
    }
    setLinkError(undefined)
    return links.includes(typed) ? links : [...links, typed]
  }

  const addLink = () => {
    const next = withTypedLink()
    if (!next) return
    setLinks(next)
    setLink('')
  }

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    if (description.trim() === '') {
      setError('Describe el avance')
      return
    }
    // Un enlace escrito pero sin añadir también se envía: no se pierde por olvidar el botón
    const allLinks = withTypedLink()
    if (!allLinks) return
    setError(undefined)
    try {
      await addProgress.mutateAsync({ id: requirementId, input: { description: description.trim(), percent, files, links: allLinks } })
      toast.success('Avance registrado')
      setDescription('')
      setFiles([])
      setLinks([])
      setLink('')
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

      <FilePicker files={files} onChange={setFiles} />

      {/* El botón va fuera del campo (que admite un solo control) y baja lo que mide la etiqueta para quedar a su altura */}
      <div className="grid grid-cols-[minmax(0,1fr)_auto] items-start gap-2">
        <FormField label="Evidencia por enlace" error={linkError} hint="Si la imagen o el video ya está en internet, pega su dirección en vez de subir el archivo.">
          <Input
            type="url"
            inputMode="url"
            autoComplete="off"
            placeholder="https://…"
            value={link}
            onChange={(event) => setLink(event.target.value)}
            onKeyDown={(event) => {
              if (event.key === 'Enter') {
                event.preventDefault()
                addLink()
              }
            }}
          />
        </FormField>
        <Button variant="secondary" onClick={addLink} disabled={link.trim() === ''} className="mt-[26px]">
          <Link2 />
          Añadir enlace
        </Button>
      </div>
      {links.length > 0 && (
        <ul className="space-y-1.5">
          {links.map((added) => (
            <li key={added} className="flex items-center justify-between gap-3 rounded-control bg-surface py-1.5 pr-1.5 pl-3 text-sm ring-1 ring-line">
              <span className="min-w-0 truncate" title={added}>
                {added}
              </span>
              <Button variant="ghost" size="icon-sm" aria-label={`Quitar el enlace ${added}`} onClick={() => setLinks(links.filter((other) => other !== added))}>
                <X />
              </Button>
            </li>
          ))}
        </ul>
      )}

      <div className="flex justify-end">
        <Button type="submit" loading={addProgress.isPending}>
          Registrar avance
        </Button>
      </div>
    </form>
  )
}
