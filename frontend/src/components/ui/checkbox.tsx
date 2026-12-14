import { Check } from 'lucide-react'
import { Checkbox as RadixCheckbox } from 'radix-ui'
import type { ComponentProps } from 'react'
import { cn } from '@/lib/utils'

/** Casilla de verificación: <Checkbox checked={hecho} onCheckedChange={(v) => setHecho(v === true)} /> */
export function Checkbox({ className, ...props }: ComponentProps<typeof RadixCheckbox.Root>) {
  return (
    <RadixCheckbox.Root
      className={cn(
        'flex size-5 shrink-0 items-center justify-center rounded-full ring-1 ring-muted/60 transition-colors ring-inset data-[state=checked]:bg-brand-strong data-[state=checked]:ring-brand-strong',
        className,
      )}
      {...props}
    >
      <RadixCheckbox.Indicator>
        <Check className="size-3.5 text-white" strokeWidth={3} aria-hidden />
      </RadixCheckbox.Indicator>
    </RadixCheckbox.Root>
  )
}
