import { api } from '@/lib/api'
import type { Project, ProjectInput, ProjectOverview } from './types'

/** Llamadas al backend para proyectos. Crear y editar es solo para la gerencia (ADMIN). */
export const projectsApi = {
  /** Los proyectos que la persona puede ver. */
  list: () => api.get<Project[]>('/projects'),
  create: (input: ProjectInput) => api.post<Project>('/projects', input),
  update: (id: number, input: ProjectInput) => api.put<Project>(`/projects/${id}`, input),
  /** Las cifras de cada proyecto visible que tiene requerimientos. */
  overviews: () => api.get<ProjectOverview[]>('/requirements/overview/projects'),
}
