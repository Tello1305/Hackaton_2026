/** Formato estándar de TODAS las respuestas del backend. */
export interface ApiResponse<T> {
  success: boolean
  message?: string
  data?: T
  timestamp?: string
}

/** Respuesta paginada del backend. */
export interface Page<T> {
  content: T[]
  page: {
    size: number
    number: number
    totalElements: number
    totalPages: number
  }
}

/** Parámetros de paginación que acepta el backend. */
export interface PageParams {
  page?: number
  size?: number
  sort?: string
}
