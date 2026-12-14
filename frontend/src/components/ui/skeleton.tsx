import type { ComponentProps } from 'react'
import { cn } from '@/lib/utils'

/** Bloque gris animado que ocupa el lugar del contenido mientras carga. */
export function Skeleton({ className, ...props }: ComponentProps<'div'>) {
  return <div aria-hidden className={cn('animate-pulse rounded-lg bg-sunken', className)} {...props} />
}
