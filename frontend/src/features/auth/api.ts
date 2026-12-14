import { api } from '@/lib/api'
import type { AuthResponse, LoginInput, RegisterInput, SessionUser } from './types'

/** Llamadas al backend sobre la sesión y la cuenta propia. */
export const authApi = {
  login: (input: LoginInput) => api.post<AuthResponse>('/auth/login', input),
  register: (input: RegisterInput) => api.post<AuthResponse>('/auth/register', input),
  me: () => api.get<SessionUser>('/auth/me'),
  updateProfile: (input: { name: string; phone: string | null }) => api.put<SessionUser>('/auth/me', input),
  changePassword: (input: { currentPassword: string; newPassword: string }) => api.put<void>('/auth/me/password', input),
}
