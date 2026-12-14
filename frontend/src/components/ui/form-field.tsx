import { CircleAlert } from 'lucide-react'
import { Slot } from 'radix-ui'
import { useId, type ReactNode } from 'react'
import { cn } from '@/lib/utils'

interface FormFieldProps {
  label: string
  /** Mensaje de error del campo. Si existe, el campo se marca en rojo. */
  error?: string
  /** Ayuda breve bajo el campo. */
  hint?: string
  className?: string
  /** Un solo control, directamente dentro: <Input>, <Textarea>, <Select>... (con <Controller>, pon el FormField dentro de su render). */
  children: ReactNode
}

/**
 * Envuelve un control con su etiqueta, ayuda y mensaje de error, ya conectados para accesibilidad.
 *   <FormField label="Nombre" error={errors.name?.message}>
 *     <Input {...register('name')} />
 *   </FormField>
 */
export function FormField({ label, error, hint, className, children }: FormFieldProps) {
  const id = useId()
  const messageId = `${id}-message`
  return (
    <div className={cn('space-y-1.5', className)}>
      <label htmlFor={id} className="block text-sm font-medium text-ink">
        {label}
      </label>
      <Slot.Root id={id} aria-invalid={error ? true : undefined} aria-describedby={error || hint ? messageId : undefined}>
        {children}
      </Slot.Root>
      {error ? (
        <p id={messageId} className="flex items-start gap-1.5 text-sm text-danger">
          <CircleAlert className="mt-0.5 size-3.5 shrink-0" aria-hidden />
          {error}
        </p>
      ) : hint ? (
        <p id={messageId} className="text-sm text-muted">
          {hint}
        </p>
      ) : null}
    </div>
  )
}
