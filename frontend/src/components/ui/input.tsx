import type { ComponentProps } from 'react'
import { cn } from '@/lib/utils'

export const fieldClasses =
  'w-full rounded-control bg-raised px-3.5 text-sm text-ink ring-1 ring-line ring-inset transition-shadow placeholder:text-muted/70 focus-visible:ring-2 focus-visible:ring-brand focus-visible:outline-none disabled:cursor-not-allowed disabled:opacity-60 aria-invalid:ring-danger'

/** Campo de texto. Úsalo dentro de <FormField> para tener etiqueta y mensaje de error. */
export function Input({ className, ...props }: ComponentProps<'input'>) {
  return <input className={cn(fieldClasses, 'h-10', className)} {...props} />
}

/** Campo de texto de varias líneas. */
export function Textarea({ className, ...props }: ComponentProps<'textarea'>) {
  return <textarea className={cn(fieldClasses, 'min-h-24 resize-y py-2.5', className)} {...props} />
}
