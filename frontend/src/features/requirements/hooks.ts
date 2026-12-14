import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { requirementsApi } from './api'
import type { FeedFilters, ProgressInput, RequirementFilters, RequirementInput, RiskInput } from './types'

const KEY = ['requirements']

/**
 * Cada cuánto se vuelve a consultar sola la información (en milisegundos).
 * Así el cliente ve los avances nuevos sin recargar la página.
 */
const LIVE_REFRESH_MS = 15_000

/** Lista paginada de requerimientos. Se vuelve a consultar sola cuando cambian los filtros. */
export function useRequirements(filters: RequirementFilters) {
  return useQuery({
    queryKey: [...KEY, 'list', filters],
    queryFn: () => requirementsApi.list(filters),
    placeholderData: keepPreviousData,
    refetchInterval: LIVE_REFRESH_MS,
  })
}

/** Cifras de conjunto de los requerimientos. Se refrescan solas. */
export function useOverview(projectId?: number) {
  return useQuery({ queryKey: [...KEY, 'overview', projectId ?? 'all'], queryFn: () => requirementsApi.overview(projectId), refetchInterval: LIVE_REFRESH_MS })
}

/** Un requerimiento con todo su historial. */
export function useRequirement(id: number) {
  return useQuery({
    queryKey: [...KEY, 'detail', id],
    queryFn: () => requirementsApi.get(id),
    enabled: Number.isFinite(id),
    refetchInterval: LIVE_REFRESH_MS,
  })
}

/** Avances de todos los requerimientos en un rango de fechas. */
export function useProgressFeed(filters: FeedFilters) {
  return useQuery({
    queryKey: [...KEY, 'feed', filters],
    queryFn: () => requirementsApi.feed(filters),
    placeholderData: keepPreviousData,
    refetchInterval: LIVE_REFRESH_MS,
  })
}

/** Acciones sobre requerimientos. Al terminar cualquiera, las listas y el detalle se refrescan. */
export function useRequirementMutations() {
  const queryClient = useQueryClient()
  // Las cifras de cada proyecto también cambian con cada avance, riesgo o cierre
  const refresh = () => {
    queryClient.invalidateQueries({ queryKey: KEY })
    queryClient.invalidateQueries({ queryKey: ['projects', 'overviews'] })
  }
  return {
    create: useMutation({ mutationFn: (input: RequirementInput) => requirementsApi.create(input), onSuccess: refresh }),
    update: useMutation({ mutationFn: ({ id, input }: { id: number; input: RequirementInput }) => requirementsApi.update(id, input), onSuccess: refresh }),
    close: useMutation({ mutationFn: ({ id, note }: { id: number; note: string }) => requirementsApi.close(id, note), onSuccess: refresh }),
    approve: useMutation({ mutationFn: ({ id, comment }: { id: number; comment: string }) => requirementsApi.approve(id, comment), onSuccess: refresh }),
    returnToTeam: useMutation({ mutationFn: ({ id, reason }: { id: number; reason: string }) => requirementsApi.returnToTeam(id, reason), onSuccess: refresh }),
    // Al borrar se refrescan las listas, pero no el detalle: el requerimiento borrado ya no existe
    remove: useMutation({
      mutationFn: (id: number) => requirementsApi.remove(id),
      onSuccess: () => {
        queryClient.invalidateQueries({ queryKey: [...KEY, 'list'] })
        queryClient.invalidateQueries({ queryKey: [...KEY, 'feed'] })
        queryClient.invalidateQueries({ queryKey: ['projects'] })
      },
    }),
    addAttachments: useMutation({ mutationFn: ({ id, files }: { id: number; files: File[] }) => requirementsApi.addAttachments(id, files), onSuccess: refresh }),
    addProgress: useMutation({ mutationFn: ({ id, input }: { id: number; input: ProgressInput }) => requirementsApi.addProgress(id, input), onSuccess: refresh }),
    addRisk: useMutation({ mutationFn: ({ id, input }: { id: number; input: RiskInput }) => requirementsApi.addRisk(id, input), onSuccess: refresh }),
    mitigateRisk: useMutation({ mutationFn: ({ riskId, mitigation }: { riskId: number; mitigation: string }) => requirementsApi.mitigateRisk(riskId, mitigation), onSuccess: refresh }),
    removeProgress: useMutation({ mutationFn: (updateId: number) => requirementsApi.removeProgress(updateId), onSuccess: refresh }),
    removeRisk: useMutation({ mutationFn: (riskId: number) => requirementsApi.removeRisk(riskId), onSuccess: refresh }),
  }
}
