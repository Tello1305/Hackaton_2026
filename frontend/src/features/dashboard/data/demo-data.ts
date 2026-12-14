/**
 * DATOS DE EJEMPLO DEL PANEL
 * Son inventados: sirven para ver el diseño funcionando.
 * Cuando exista el backend real, reemplaza cada bloque por una consulta (ver features/items/hooks.ts).
 */
import type { BadgeTone } from '@/components/ui/badge'

export type ProjectStatus = 'COMPLETED' | 'DELAYED' | 'AT_RISK' | 'ONGOING'

export const PROJECT_STATUS: Record<ProjectStatus, { label: string; tone: BadgeTone; ring: 'success' | 'warning' | 'danger' | 'brand' }> = {
  COMPLETED: { label: 'Completado', tone: 'success', ring: 'success' },
  DELAYED: { label: 'Retrasado', tone: 'warning', ring: 'warning' },
  AT_RISK: { label: 'En riesgo', tone: 'danger', ring: 'danger' },
  ONGOING: { label: 'En curso', tone: 'brand', ring: 'brand' },
}

export interface Project {
  id: number
  name: string
  manager: string
  dueDate: string
  status: ProjectStatus
  progress: number
}

export const projects: Project[] = [
  { id: 1, name: 'Portal web de Nelsa', manager: 'Omar Prado', dueDate: '2026-05-25', status: 'COMPLETED', progress: 100 },
  { id: 2, name: 'App de analítica Datascale', manager: 'Nelson Mando', dueDate: '2026-06-20', status: 'DELAYED', progress: 35 },
  { id: 3, name: 'Identidad de Canal Media', manager: 'Tirsa Priya', dueDate: '2026-07-13', status: 'AT_RISK', progress: 68 },
  { id: 4, name: 'App iOS de Corlax', manager: 'Mateo Henríquez', dueDate: '2026-12-20', status: 'COMPLETED', progress: 100 },
  { id: 5, name: 'Constructor de sitios', manager: 'Susana Rao', dueDate: '2027-03-15', status: 'ONGOING', progress: 50 },
]

export const progressSummary = { completedPercent: 72, completed: 26, delayed: 35, ongoing: 35 }

export interface Task {
  id: number
  title: string
  status: 'APPROVED' | 'IN_REVIEW' | 'ONGOING'
  done: boolean
  important: boolean
}

export const TASK_STATUS: Record<Task['status'], { label: string; tone: BadgeTone }> = {
  APPROVED: { label: 'Aprobada', tone: 'success' },
  IN_REVIEW: { label: 'En revisión', tone: 'danger' },
  ONGOING: { label: 'En curso', tone: 'brand' },
}

export const tasks: Task[] = [
  { id: 1, title: 'Definir el flujo de registro de la app social', status: 'APPROVED', done: true, important: true },
  { id: 2, title: 'Revisar el flujo de pagos con el cliente', status: 'IN_REVIEW', done: true, important: true },
  { id: 3, title: 'Página de inicio del proyecto fintech', status: 'IN_REVIEW', done: true, important: false },
  { id: 4, title: 'Prototipo interactivo de las pantallas de Deltamine', status: 'ONGOING', done: false, important: true },
  { id: 5, title: 'Pruebas con usuarios del prototipo', status: 'APPROVED', done: true, important: false },
]

export const workload = [
  { label: 'Sam', value: 7 },
  { label: 'Meldy', value: 8 },
  { label: 'Ken', value: 2 },
  { label: 'Dmitry', value: 10 },
  { label: 'Vego', value: 8 },
  { label: 'Kadin', value: 2 },
  { label: 'Melm', value: 4 },
]

export const monthlyActivity = [
  { month: 'Jul', created: 14, closed: 9 },
  { month: 'Ago', created: 18, closed: 12 },
  { month: 'Sep', created: 16, closed: 17 },
  { month: 'Oct', created: 22, closed: 15 },
  { month: 'Nov', created: 19, closed: 21 },
  { month: 'Dic', created: 25, closed: 22 },
]

export const hoursByArea = [
  { name: 'Desarrollo', value: 482 },
  { name: 'Diseño', value: 261 },
  { name: 'Pruebas', value: 173 },
  { name: 'Gestión', value: 106 },
]
