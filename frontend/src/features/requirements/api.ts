import { api } from '@/lib/api'
import type { ProjectOverview } from '@/features/projects/types'
import type { Page } from '@/types/api'
import type { FeedFilters, ProgressInput, ProgressUpdate, Requirement, RequirementDetail, RequirementFilters, RequirementInput, Risk, RiskInput } from './types'

/** Llamadas al backend para requerimientos, avances y riesgos. */
export const requirementsApi = {
  list: (filters: RequirementFilters) => api.get<Page<Requirement>>('/requirements', filters),
  get: (id: number) => api.get<RequirementDetail>(`/requirements/${id}`),
  create: (input: RequirementInput) => api.post<RequirementDetail>('/requirements', input),
  update: (id: number, input: RequirementInput) => api.put<RequirementDetail>(`/requirements/${id}`, input),
  close: (id: number, note: string) => api.post<RequirementDetail>(`/requirements/${id}/close`, { note }),
  /** El cliente da su conformidad a un requerimiento cerrado, o lo devuelve al equipo diciendo qué falta. */
  approve: (id: number, comment: string) => api.post<RequirementDetail>(`/requirements/${id}/approve`, { comment }),
  returnToTeam: (id: number, reason: string) => api.post<RequirementDetail>(`/requirements/${id}/return`, { reason }),
  /** Borra el requerimiento con sus avances, evidencias y riesgos. Solo la gerencia. */
  remove: (id: number) => api.delete(`/requirements/${id}`),

  /** Un avance se envía como formulario porque puede llevar imágenes y videos. */
  addProgress: (id: number, input: ProgressInput) => {
    const form = new FormData()
    form.append('description', input.description)
    form.append('percent', String(input.percent))
    input.files.forEach((file) => form.append('files', file))
    input.links.forEach((link) => form.append('links', link))
    return api.upload<RequirementDetail>(`/requirements/${id}/progress`, form)
  },

  /** Imágenes o videos que acompañan al pedido (el "antes"). Los sube quien lo registró o el equipo. */
  addAttachments: (id: number, files: File[]) => {
    const form = new FormData()
    files.forEach((file) => form.append('files', file))
    return api.upload<RequirementDetail>(`/requirements/${id}/attachments`, form)
  },

  addRisk: (id: number, input: RiskInput) => api.post<RequirementDetail>(`/requirements/${id}/risks`, input),
  mitigateRisk: (riskId: number, mitigation: string) => api.put<Risk>(`/risks/${riskId}/mitigate`, { mitigation }),

  /** Borran un avance (con sus evidencias) o un riesgo registrados por error. Solo la gerencia. */
  removeProgress: (updateId: number) => api.delete<RequirementDetail>(`/progress/${updateId}`),
  removeRisk: (riskId: number) => api.delete<RequirementDetail>(`/risks/${riskId}`),

  /** Cifras de conjunto: totales por estado, avance promedio y riesgos abiertos. */
  overview: (projectId?: number) => api.get<ProjectOverview>('/requirements/overview', { projectId }),

  /** Avances de todos los requerimientos entre dos fechas. */
  feed: (filters: FeedFilters) => api.get<Page<ProgressUpdate>>('/progress', filters),

  /** Excel con los mismos filtros que la lista. */
  exportExcel: (filters: Omit<RequirementFilters, 'page' | 'size' | 'sort'>) => api.download('/requirements/export', filters),
}
