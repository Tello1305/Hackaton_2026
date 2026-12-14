import { API_URL } from '@/config/app'

/** Dirección del backend sin el "/api" final: http://localhost:8080 */
const BACKEND_URL = API_URL.replace(/\/api\/?$/, '')

/**
 * Convierte la ruta de un archivo que devuelve el backend ("/api/files/...") en una dirección que el navegador puede abrir.
 * Si ya es una dirección completa (una evidencia puesta como enlace), se deja tal cual.
 */
export function fileUrl(path: string) {
  return /^https?:\/\//i.test(path) ? path : `${BACKEND_URL}${path}`
}

/** 1536000 -> "1.5 MB" */
export function formatFileSize(bytes: number) {
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${Math.round(bytes / 1024)} KB`
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`
}

/** Guarda en el equipo un archivo que ya está en memoria (por ejemplo el Excel que devolvió api.download). */
export function saveBlob(blob: Blob, fileName: string) {
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = fileName
  document.body.appendChild(link)
  link.click()
  link.remove()
  URL.revokeObjectURL(url)
}
