import { DropdownMenu as RadixMenu } from 'radix-ui'
import type { ComponentProps, ReactNode } from 'react'
import { cn } from '@/lib/utils'

interface DropdownMenuProps {
  /** El botón que abre el menú. */
  trigger: ReactNode
  children: ReactNode
  align?: 'start' | 'end'
}

/**
 * Menú desplegable de acciones.
 *   <DropdownMenu trigger={<Button>Opciones</Button>}>
 *     <DropdownMenuItem onSelect={editar}>Editar</DropdownMenuItem>
 *   </DropdownMenu>
 */
export function DropdownMenu({ trigger, children, align = 'end' }: DropdownMenuProps) {
  return (
    <RadixMenu.Root>
      <RadixMenu.Trigger asChild>{trigger}</RadixMenu.Trigger>
      <RadixMenu.Portal>
        <RadixMenu.Content
          align={align}
          sideOffset={6}
          className="z-50 min-w-44 animate-pop-in rounded-control bg-raised p-1 shadow-pop ring-1 ring-line"
        >
          {children}
        </RadixMenu.Content>
      </RadixMenu.Portal>
    </RadixMenu.Root>
  )
}

export function DropdownMenuItem({ className, destructive, ...props }: ComponentProps<typeof RadixMenu.Item> & { destructive?: boolean }) {
  return (
    <RadixMenu.Item
      className={cn(
        'flex cursor-default items-center gap-2.5 rounded-lg px-2.5 py-2 text-sm outline-none select-none data-disabled:opacity-50 data-highlighted:bg-canvas [&_svg]:size-4 [&_svg]:text-muted',
        destructive && 'text-danger data-highlighted:bg-danger-soft [&_svg]:text-danger',
        className,
      )}
      {...props}
    />
  )
}

export function DropdownMenuSeparator() {
  return <RadixMenu.Separator className="my-1 h-px bg-line" />
}

export function DropdownMenuLabel({ children }: { children: ReactNode }) {
  return <RadixMenu.Label className="px-2.5 py-1.5 text-xs text-muted">{children}</RadixMenu.Label>
}
