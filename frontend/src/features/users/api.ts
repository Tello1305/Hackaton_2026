import { api } from '@/lib/api'
import type { Page } from '@/types/api'
import type { User, UserCreateInput, UserFilters, UserUpdateInput } from './types'

/** Llamadas al backend para administrar usuarios (solo ADMIN). */
export const usersApi = {
  list: (filters: UserFilters) => api.get<Page<User>>('/users', filters),
  create: (input: UserCreateInput) => api.post<User>('/users', input),
  update: (id: number, input: UserUpdateInput) => api.put<User>(`/users/${id}`, input),
  resetPassword: (id: number, password: string) => api.put<void>(`/users/${id}/password`, { password }),
  remove: (id: number) => api.delete(`/users/${id}`),
}
