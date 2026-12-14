import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { projectsApi } from './api'
import type { ProjectInput } from './types'

const KEY = ['projects']

/** Los proyectos que la persona puede ver. Lo usan los selectores de proyecto de todas las pantallas. */
export function useProjects() {
  return useQuery({ queryKey: [...KEY, 'list'], queryFn: projectsApi.list, staleTime: 30_000 })
}

/** Las cifras de cada proyecto. Se refrescan solas para ver los avances nuevos. */
export function useProjectOverviews() {
  return useQuery({ queryKey: [...KEY, 'overviews'], queryFn: projectsApi.overviews, refetchInterval: 15_000 })
}

export function useProjectMutations() {
  const queryClient = useQueryClient()
  const refresh = () => queryClient.invalidateQueries({ queryKey: KEY })
  return {
    create: useMutation({ mutationFn: (input: ProjectInput) => projectsApi.create(input), onSuccess: refresh }),
    update: useMutation({ mutationFn: ({ id, input }: { id: number; input: ProjectInput }) => projectsApi.update(id, input), onSuccess: refresh }),
  }
}
