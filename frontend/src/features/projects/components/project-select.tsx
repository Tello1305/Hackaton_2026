import { Select } from '@/components/ui/select'
import { MULTI_PROJECT } from '@/config/app'
import { useProjects } from '../hooks'

/** Valor del selector cuando no se filtra por ningún proyecto. */
// eslint-disable-next-line react-refresh/only-export-components
export const ALL_PROJECTS = 'ALL'

interface ProjectFilterProps {
  /** Id del proyecto elegido (como texto) o ALL_PROJECTS. */
  value: string
  onChange: (value: string) => void
}

/**
 * Filtro por proyecto para las listas. No se muestra si el sistema se usa con un solo proyecto
 * (config/app.ts) o si la persona solo ve uno: no hay nada que elegir.
 */
export function ProjectFilter({ value, onChange }: ProjectFilterProps) {
  const projects = useProjects()
  if (!MULTI_PROJECT || !projects.data || projects.data.length < 2) return null
  const options = [{ value: ALL_PROJECTS, label: 'Todos los proyectos' }, ...projects.data.map((project) => ({ value: String(project.id), label: project.name }))]
  return <Select appearance="pill" aria-label="Filtrar por proyecto" options={options} value={value} onValueChange={onChange} className="w-56" />
}

/** Convierte el valor del filtro en el id que espera el backend (o nada, si son todos). */
// eslint-disable-next-line react-refresh/only-export-components
export function projectIdOf(value: string) {
  return value === ALL_PROJECTS ? undefined : Number(value)
}
