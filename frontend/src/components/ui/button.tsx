import { cva, type VariantProps } from 'class-variance-authority'
import { LoaderCircle } from 'lucide-react'
import { Slot } from 'radix-ui'
import type { ComponentProps } from 'react'
import { cn } from '@/lib/utils'

const buttonVariants = cva(
  'inline-flex shrink-0 items-center justify-center gap-2 rounded-full font-medium whitespace-nowrap transition-colors disabled:pointer-events-none disabled:opacity-50 [&_svg]:size-4 [&_svg]:shrink-0',
  {
    variants: {
      variant: {
        primary: 'bg-brand-strong text-white hover:bg-night-soft',
        brand: 'bg-brand-strong text-white hover:bg-brand-strong/90',
        secondary: 'bg-raised text-ink ring-1 ring-line ring-inset hover:bg-canvas',
        ghost: 'text-ink hover:bg-sunken/70',
        danger: 'bg-danger text-white hover:bg-danger/90',
        link: 'h-auto rounded-none p-0 text-brand-strong underline-offset-4 hover:underline',
      },
      size: {
        sm: 'h-8 px-3 text-sm',
        md: 'h-10 px-4 text-sm',
        lg: 'h-12 px-6 text-base',
        icon: 'size-10',
        'icon-sm': 'size-8',
      },
    },
    compoundVariants: [{ variant: 'link', class: 'h-auto px-0' }],
    defaultVariants: { variant: 'primary', size: 'md' },
  },
)

interface ButtonProps extends ComponentProps<'button'>, VariantProps<typeof buttonVariants> {
  /** Muestra un indicador de carga y bloquea el botón. */
  loading?: boolean
  /** Renderiza el hijo (por ejemplo un <Link>) con el aspecto del botón. */
  asChild?: boolean
}

/**
 * Botón del sistema.
 *   <Button>Guardar</Button>
 *   <Button variant="secondary" size="sm">Cancelar</Button>
 *   <Button loading={guardando}>Guardar cambios</Button>
 */
export function Button({ className, variant, size, loading, asChild, children, disabled, type, ...props }: ButtonProps) {
  const classes = cn(buttonVariants({ variant, size }), className)
  if (asChild) {
    return (
      <Slot.Root className={classes} {...props}>
        {children}
      </Slot.Root>
    )
  }
  return (
    <button type={type ?? 'button'} className={classes} disabled={disabled || loading} aria-busy={loading} {...props}>
      {loading && <LoaderCircle className="animate-spin" aria-hidden />}
      {children}
    </button>
  )
}
