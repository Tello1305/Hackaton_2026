/** Roles del sistema. Deben coincidir con el enum Role del backend. */
export const ROLES = ['ADMIN', 'SUPERVISOR', 'USER'] as const
export type Role = (typeof ROLES)[number]

/**
 * Nombre de cada rol tal como lo ve la persona.
 * ADMIN = gerencia, SUPERVISOR = equipo que desarrolla, USER = cliente que pide los requerimientos.
 */
export const ROLE_LABELS: Record<Role, string> = {
  ADMIN: 'Gerencia',
  SUPERVISOR: 'Equipo técnico',
  USER: 'Cliente',
}

export const ROLE_DESCRIPTIONS: Record<Role, string> = {
  ADMIN: 'Ve todo, registra avances, riesgos y cierres, y administra usuarios',
  SUPERVISOR: 'Registra avances, riesgos y cierres; no administra usuarios',
  USER: 'Registra requerimientos y consulta su avance',
}

/** La persona que tiene la sesión abierta. */
export interface SessionUser {
  id: number
  name: string
  email: string
  /** Número de WhatsApp en formato internacional ("+51987654321"), o null si no tiene. */
  phone: string | null
  role: Role
}

export interface AuthResponse {
  token: string
  user: SessionUser
}

export interface LoginInput {
  email: string
  password: string
}

export interface RegisterInput {
  name: string
  email: string
  password: string
}
