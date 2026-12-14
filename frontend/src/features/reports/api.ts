import { api } from '@/lib/api'
import type { Page, PageParams } from '@/types/api'
import type { ReportDetail, ReportInput, ReportPreview, ReportSummary } from './types'

/** La IA puede tardar en redactar: estas llamadas esperan hasta 90 segundos. */
const AI_WAIT_MS = 90_000

/** Llamadas al backend para los reportes de avance. */
export const reportsApi = {
  list: (params: PageParams) => api.get<Page<ReportSummary>>('/reports', params),
  get: (id: number) => api.get<ReportDetail>(`/reports/${id}`),
  /** Sin fechas: qué cubriría un reporte desde el último generado. */
  preview: (range: { from?: string; to?: string }) => api.get<ReportPreview>('/reports/preview', range),
  generate: (input: ReportInput) => api.post<ReportDetail>('/reports', input, AI_WAIT_MS),
  rewriteSummary: (id: number) => api.post<ReportDetail>(`/reports/${id}/summary`, undefined, AI_WAIT_MS),
  remove: (id: number) => api.delete(`/reports/${id}`),
}
