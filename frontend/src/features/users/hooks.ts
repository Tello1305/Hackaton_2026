import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { usersApi } from './api'
import type { UserCreateInput, UserFilters, UserUpdateInput } from './types'

const KEY = ['users']

/** Lista paginada de usuarios. Se vuelve a consultar sola cuando cambian los filtros. */
export function useUsers(filters: UserFilters) {
  return useQuery({ queryKey: [...KEY, filters], queryFn: () => usersApi.list(filters), placeholderData: keepPreviousData })
}

/** Acciones sobre usuarios. Al terminar cualquiera, la lista se refresca. */
export function useUserMutations() {
  const queryClient = useQueryClient()
  const refresh = () => queryClient.invalidateQueries({ queryKey: KEY })
  return {
    create: useMutation({ mutationFn: (input: UserCreateInput) => usersApi.create(input), onSuccess: refresh }),
    update: useMutation({ mutationFn: ({ id, input }: { id: number; input: UserUpdateInput }) => usersApi.update(id, input), onSuccess: refresh }),
    resetPassword: useMutation({ mutationFn: ({ id, password }: { id: number; password: string }) => usersApi.resetPassword(id, password) }),
    remove: useMutation({ mutationFn: (id: number) => usersApi.remove(id), onSuccess: refresh }),
  }
}
