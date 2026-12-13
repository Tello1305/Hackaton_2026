import { cn, initials } from '@/lib/utils'

const sizes = { sm: 'size-7 text-xs', md: 'size-9 text-sm', lg: 'size-14 text-lg' }

/** Círculo con las iniciales de una persona: <Avatar name="Ana Pérez" /> */
export function Avatar({ name, size = 'md', className }: { name: string; size?: keyof typeof sizes; className?: string }) {
  return (
    <span aria-hidden className={cn('inline-flex shrink-0 items-center justify-center rounded-full bg-brand-soft font-semibold text-brand-strong', sizes[size], className)}>
      {initials(name)}
    </span>
  )
}
