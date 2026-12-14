import { z } from 'zod'

/** Formato internacional: "+", código de país y número. Es el mismo que valida el backend (PhoneNumbers). */
const INTERNATIONAL = /^\+[1-9]\d{7,14}$/

/** Quita espacios, guiones y paréntesis: "+51 987 654 321" pasa a "+51987654321". */
function cleanPhone(value: string) {
  return value.replace(/[\s().-]/g, '').replace(/^00/, '+')
}

/**
 * Campo de formulario para un número de teléfono opcional.
 *   const schema = z.object({ phone: optionalPhone })
 */
export const optionalPhone = z
  .string()
  .trim()
  .refine((value) => value === '' || INTERNATIONAL.test(cleanPhone(value)), 'Escribe el número con el código de país, por ejemplo +51 987 654 321')

/** Lo que se envía al backend: el número limpio, o null si el campo quedó vacío. */
export function phoneOrNull(value: string): string | null {
  return value.trim() === '' ? null : cleanPhone(value)
}
