import { Switch as RadixSwitch } from 'radix-ui'
import type { ComponentProps } from 'react'
import { cn } from '@/lib/utils'

/** Interruptor de encendido/apagado: <Switch checked={activo} onCheckedChange={setActivo} /> */
export function Switch({ className, ...props }: ComponentProps<typeof RadixSwitch.Root>) {
  return (
    <RadixSwitch.Root
      className={cn(
        'inline-flex h-6 w-11 shrink-0 items-center rounded-full bg-sunken p-0.5 transition-colors data-[state=checked]:bg-success disabled:opacity-50',
        className,
      )}
      {...props}
    >
      <RadixSwitch.Thumb className="size-5 rounded-full bg-white shadow-sm transition-transform data-[state=checked]:translate-x-5" />
    </RadixSwitch.Root>
  )
}
