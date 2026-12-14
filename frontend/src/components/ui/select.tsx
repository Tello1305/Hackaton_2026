import { Check, ChevronDown } from 'lucide-react'
import { Select as RadixSelect } from 'radix-ui'
import type { ComponentProps } from 'react'
import { cn } from '@/lib/utils'
import { fieldClasses } from './input'

export interface SelectOption {
  value: string
  label: string
}

interface SelectProps extends Omit<ComponentProps<typeof RadixSelect.Trigger>, 'value' | 'onChange'> {
  options: SelectOption[]
  value?: string
  onValueChange: (value: string) => void
  placeholder?: string
  /** "pill" es la versión compacta y redondeada para filtros. */
  appearance?: 'field' | 'pill'
}

/**
 * Lista desplegable.
 *   <Select options={[{ value: 'ACTIVE', label: 'Activo' }]} value={estado} onValueChange={setEstado} />
 */
export function Select({ options, value, onValueChange, placeholder, appearance = 'field', className, ...props }: SelectProps) {
  return (
    <RadixSelect.Root value={value} onValueChange={onValueChange}>
      <RadixSelect.Trigger
        className={cn(
          appearance === 'field'
            ? cn(fieldClasses, 'h-10')
            : 'h-9 rounded-full bg-raised px-3.5 text-sm ring-1 ring-line ring-inset',
          'inline-flex items-center justify-between gap-2 text-left data-placeholder:text-muted',
          className,
        )}
        {...props}
      >
        <RadixSelect.Value placeholder={placeholder} />
        <RadixSelect.Icon>
          <ChevronDown className="size-4 text-muted" aria-hidden />
        </RadixSelect.Icon>
      </RadixSelect.Trigger>
      <RadixSelect.Portal>
        <RadixSelect.Content
          position="popper"
          sideOffset={6}
          className="z-50 max-h-72 min-w-(--radix-select-trigger-width) animate-pop-in overflow-auto rounded-control bg-raised p-1 shadow-pop ring-1 ring-line"
        >
          <RadixSelect.Viewport>
            {options.map((option) => (
              <RadixSelect.Item
                key={option.value}
                value={option.value}
                className="flex cursor-default items-center justify-between gap-3 rounded-lg px-2.5 py-2 text-sm outline-none select-none data-highlighted:bg-canvas"
              >
                <RadixSelect.ItemText>{option.label}</RadixSelect.ItemText>
                <RadixSelect.ItemIndicator>
                  <Check className="size-4 text-brand-strong" aria-hidden />
                </RadixSelect.ItemIndicator>
              </RadixSelect.Item>
            ))}
          </RadixSelect.Viewport>
        </RadixSelect.Content>
      </RadixSelect.Portal>
    </RadixSelect.Root>
  )
}
