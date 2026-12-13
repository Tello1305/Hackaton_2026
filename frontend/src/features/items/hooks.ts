import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { itemsApi } from './api'
import type { ItemFilters, ItemInput } from './types'

export const ITEMS_KEY = ['items']

export function useItems(filters: ItemFilters) {
  return useQuery({ queryKey: [...ITEMS_KEY, filters], queryFn: () => itemsApi.list(filters), placeholderData: keepPreviousData })
}

/** Acciones sobre items. Al terminar cualquiera, la lista se refresca. */
export function useItemMutations() {
  const queryClient = useQueryClient()
  const refresh = () => queryClient.invalidateQueries({ queryKey: ITEMS_KEY })
  return {
    create: useMutation({ mutationFn: (input: ItemInput) => itemsApi.create(input), onSuccess: refresh }),
    update: useMutation({ mutationFn: ({ id, input }: { id: number; input: ItemInput }) => itemsApi.update(id, input), onSuccess: refresh }),
    remove: useMutation({ mutationFn: (id: number) => itemsApi.remove(id), onSuccess: refresh }),
  }
}
