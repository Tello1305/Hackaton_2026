import type { Role } from '@/features/auth/types'
import type { PageParams } from '@/types/api'

export interface User {
  id: number
  name: string
  email: string
  /** Número de WhatsApp en formato internacional ("+51987654321"), o null si no tiene. */
  phone: string | null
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
  phone: string | null
}

export interface UserUpdateInput {
  name: string
  email: string
  role: Role
  active: boolean
  phone: string | null
}

export interface UserFilters extends PageParams {
  search?: string
  role?: Role
}
