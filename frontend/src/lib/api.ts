import axios, { AxiosError, type AxiosRequestConfig } from 'axios'
import { API_URL } from '@/config/app'
import type { ApiResponse } from '@/types/api'
import { ApiError } from './api-error'
import { tokenStorage } from './token-storage'

/** Evento que se dispara cuando el backend rechaza el token (sesión vencida o cuenta desactivada). */
export const SESSION_EXPIRED_EVENT = 'session:expired'

/**
 * Cliente HTTP único de la aplicación.
 * - Agrega el token de sesión a cada petición.
 * - Convierte cualquier fallo en un ApiError con un mensaje listo para mostrar.
 */
const http = axios.create({ baseURL: API_URL, timeout: 30_000 })

http.interceptors.request.use((config) => {
  const token = tokenStorage.get()
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

http.interceptors.response.use(
  (response) => response,
  (error: AxiosError<ApiResponse<unknown>>) => {
    const response = error.response

    if (!response) {
      throw new ApiError('No se pudo conectar con el servidor. Comprueba que el backend esté encendido', 0)
    }

    const isLoginAttempt = error.config?.url?.endsWith('/auth/login')
    if (response.status === 401 && !isLoginAttempt && tokenStorage.get()) {
      tokenStorage.clear()
      window.dispatchEvent(new Event(SESSION_EXPIRED_EVENT))
    }

    const body = response.data
    const message = body?.message ?? 'Ocurrió un error inesperado'
    const fieldErrors =
      response.status === 400 && body?.data && typeof body.data === 'object'
        ? (body.data as Record<string, string>)
        : undefined
    throw new ApiError(message, response.status, fieldErrors)
  },
)

/** Lo que devuelven las funciones de abajo: los datos y el mensaje del backend. */
async function request<T>(config: AxiosRequestConfig): Promise<T> {
  const response = await http.request<ApiResponse<T>>(config)
  return response.data.data as T
}

/**
 * Atajos para llamar al backend. Devuelven directamente el contenido de "data".
 *   const items = await api.get<Item[]>('/items', { name: 'bomba' })
 *   const item  = await api.post<Item>('/items', { name: 'Nuevo' })
 */
export const api = {
  get: <T>(url: string, params?: object) => request<T>({ method: 'GET', url, params }),
  /** timeoutMs: tiempo máximo de espera, para operaciones lentas (por ejemplo, las que consultan a la IA). */
  post: <T>(url: string, data?: unknown, timeoutMs?: number) => request<T>({ method: 'POST', url, data, timeout: timeoutMs }),
  put: <T>(url: string, data?: unknown) => request<T>({ method: 'PUT', url, data }),
  delete: <T = void>(url: string) => request<T>({ method: 'DELETE', url }),
  /** Para subir archivos (FormData). */
  upload: <T>(url: string, form: FormData) => request<T>({ method: 'POST', url, data: form, timeout: 300_000 }),
  /** Para descargar un archivo generado por el backend (por ejemplo un Excel). Devuelve su contenido. */
  download: async (url: string, params?: object) => {
    const response = await http.request<Blob>({ method: 'GET', url, params, responseType: 'blob', timeout: 120_000 })
    return response.data
  },
}
