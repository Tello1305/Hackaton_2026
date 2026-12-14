import { useQuery } from '@tanstack/react-query'
import { dashboardApi } from './api'

/** Cada cuánto se vuelve a consultar el tablero, para que se actualice solo. */
const LIVE_REFRESH_MS = 15_000

/** Indicadores del tablero de quien tiene la sesión abierta. */
export function useDashboard() {
  return useQuery({ queryKey: ['dashboard'], queryFn: dashboardApi.get, refetchInterval: LIVE_REFRESH_MS })
}
