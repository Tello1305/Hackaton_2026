import type { Role } from '@/features/auth/types'
import type { PageParams } from '@/types/api'

export interface User {
  id: number
  name: string
  email: string
  role: Role
  active: boolean
  createdAt: string
  updatedAt: string
}

export interface UserCreateInput {
  name: string
  email: string
  password: string
  role: Role
}

export interface UserUpdateInput {
  name: string
  email: string
  role: Role
  active: boolean
}

export interface UserFilters extends PageParams {
  search?: string
  role?: Role
}
