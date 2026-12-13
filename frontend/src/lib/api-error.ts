import type { FieldValues, Path, UseFormSetError } from 'react-hook-form'

/** Error ya traducido que entiende toda la aplicación. */
export class ApiError extends Error {
  /** Código HTTP (0 si no hubo respuesta del servidor). */
  readonly status: number
  /** Errores de validación del backend: campo -> mensaje. */
  readonly fieldErrors?: Record<string, string>

  constructor(message: string, status: number, fieldErrors?: Record<string, string>) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.fieldErrors = fieldErrors
  }
}

/** Mensaje para mostrar a la persona, sea cual sea el error. */
export function errorMessage(error: unknown, fallback = 'Ocurrió un error inesperado') {
  return error instanceof Error && error.message ? error.message : fallback
}

/**
 * Pinta en el formulario los errores por campo que devolvió el backend.
 * Devuelve true si había errores de campo (para no mostrar además un aviso general).
 */
export function applyFieldErrors<T extends FieldValues>(error: unknown, setError: UseFormSetError<T>) {
  if (!(error instanceof ApiError) || !error.fieldErrors) return false
  for (const [field, message] of Object.entries(error.fieldErrors)) {
    setError(field as Path<T>, { type: 'server', message })
  }
  return true
}
