import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import type { PageParams } from '@/types/api'
import { reportsApi } from './api'
import type { ReportInput } from './types'

const KEY = ['reports']

/** Lista de reportes, del más reciente al más antiguo. Se refresca sola para que el cliente vea los nuevos. */
export function useReports(params: PageParams & { projectId?: number }) {
  return useQuery({ queryKey: [...KEY, 'list', params], queryFn: () => reportsApi.list(params), placeholderData: keepPreviousData, refetchInterval: 15_000 })
}

export function useReport(id: number) {
  return useQuery({ queryKey: [...KEY, 'detail', id], queryFn: () => reportsApi.get(id), enabled: Number.isFinite(id) })
}

/** Qué cubriría un reporte con ese periodo. Solo se consulta mientras la ventana de generar está abierta. */
export function useReportPreview(params: { projectId?: number; from?: string; to?: string }, enabled: boolean) {
  const { projectId, ...range } = params
  return useQuery({
    queryKey: [...KEY, 'preview', params],
    queryFn: () => reportsApi.preview({ projectId: projectId as number, ...range }),
    enabled: enabled && projectId !== undefined,
    gcTime: 0,
  })
}

export function useReportMutations() {
  const queryClient = useQueryClient()
  const refresh = () => queryClient.invalidateQueries({ queryKey: KEY })
  return {
    generate: useMutation({ mutationFn: (input: ReportInput) => reportsApi.generate(input), onSuccess: refresh }),
    rewriteSummary: useMutation({ mutationFn: (id: number) => reportsApi.rewriteSummary(id), onSuccess: refresh }),
    // Al borrar solo se refresca la lista: el detalle del reporte borrado ya no existe y no debe volver a pedirse
    remove: useMutation({ mutationFn: (id: number) => reportsApi.remove(id), onSuccess: () => queryClient.invalidateQueries({ queryKey: [...KEY, 'list'] }) }),
  }
}
