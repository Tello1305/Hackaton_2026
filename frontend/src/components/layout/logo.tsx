import logoBlue from '@/assets/brand/boss-logo-blue.png'
import logoWhite from '@/assets/brand/boss-logo-white.png'
import markBlue from '@/assets/brand/boss-mark-blue.png'
import markWhite from '@/assets/brand/boss-mark-white.png'
import { APP_NAME } from '@/config/app'
import { cn } from '@/lib/utils'

interface LogoProps {
  /** Solo el símbolo (la nube), sin el nombre. Para el menú reducido. */
  compact?: boolean
  /** Versión blanca, para fondos azules u oscuros. */
  onDark?: boolean
  /** Tamaño grande, para la pantalla de inicio de sesión. */
  large?: boolean
  className?: string
}

/**
 * Logotipo de BOSS. Las imágenes están en src/assets/brand:
 * una versión blanca para fondos oscuros y una azul para fondos claros.
 */
export function Logo({ compact, onDark, large, className }: LogoProps) {
  const source = compact ? (onDark ? markWhite : markBlue) : onDark ? logoWhite : logoBlue
  return <img src={source} alt={APP_NAME} className={cn('block w-auto shrink-0', large ? 'h-20' : compact ? 'h-7' : 'h-10', className)} />
}
