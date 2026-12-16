import { clsx, type ClassValue } from 'clsx'
import { twMerge } from 'tailwind-merge'

/** Une clases de Tailwind resolviendo conflictos: cn('p-2', condicion && 'p-4') */
export function cn(...inputs: ClassValue[]) {
  return twMerge(clsx(inputs))
}

/** Iniciales para el avatar: "Ana María Pérez" -> "AP" */
export function initials(name: string) {
  // Solo cuentan las palabras que empiezan por una letra: "Lucía Ramos (IBR)" es LR, no L(
  const words = name.trim().split(/\s+/).filter((word) => /^\p{L}/u.test(word))
  if (words.length === 0) return '?'
  const first = words[0][0]
  const last = words.length > 1 ? words[words.length - 1][0] : ''
  return (first + last).toUpperCase()
}
