import { useQueryClient } from '@tanstack/react-query'
import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'
import { SESSION_EXPIRED_EVENT } from '@/lib/api'
import { tokenStorage } from '@/lib/token-storage'
import { authApi } from './api'
import type { LoginInput, RegisterInput, Role, SessionUser } from './types'

interface AuthContextValue {
  /** La persona con sesión abierta, o null si no hay sesión. */
  user: SessionUser | null
  /** true mientras se comprueba, al abrir la app, si la sesión guardada sigue siendo válida. */
  loading: boolean
  login: (input: LoginInput) => Promise<SessionUser>
  register: (input: RegisterInput) => Promise<SessionUser>
  logout: () => void
  /** true si la persona cerró sesión a propósito (no porque venció): el siguiente inicio de sesión va al panel. */
  loggedOut: boolean
  /** Actualiza los datos en pantalla después de editar el perfil. */
  setUser: (user: SessionUser) => void
  /** ¿La persona tiene alguno de estos roles? */
  hasRole: (...roles: Role[]) => boolean
}

const AuthContext = createContext<AuthContextValue | null>(null)

/**
 * Mantiene la sesión de toda la aplicación.
 * - Al abrir la app, si hay un token guardado, pregunta al backend de quién es.
 * - Si el backend rechaza el token en cualquier momento, cierra la sesión.
 */
export function AuthProvider({ children }: { children: ReactNode }) {
  const queryClient = useQueryClient()
  const [user, setUser] = useState<SessionUser | null>(null)
  const [loading, setLoading] = useState(() => tokenStorage.get() !== null)
  const [loggedOut, setLoggedOut] = useState(false)

  useEffect(() => {
    if (!tokenStorage.get()) return
    let cancelled = false
    authApi
      .me()
      .then((current) => !cancelled && setUser(current))
      .catch(() => tokenStorage.clear())
      .finally(() => !cancelled && setLoading(false))
    return () => {
      cancelled = true
    }
  }, [])

  const endSession = useCallback(() => {
    tokenStorage.clear()
    setUser(null)
    queryClient.clear()
  }, [queryClient])

  useEffect(() => {
    window.addEventListener(SESSION_EXPIRED_EVENT, endSession)
    return () => window.removeEventListener(SESSION_EXPIRED_EVENT, endSession)
  }, [endSession])

  const value = useMemo<AuthContextValue>(() => {
    const startSession = (response: { token: string; user: SessionUser }) => {
      tokenStorage.set(response.token)
      queryClient.clear()
      setLoggedOut(false)
      setUser(response.user)
      return response.user
    }
    return {
      user,
      loading,
      login: async (input) => startSession(await authApi.login(input)),
      register: async (input) => startSession(await authApi.register(input)),
      logout: () => {
        setLoggedOut(true)
        endSession()
      },
      loggedOut,
      setUser,
      hasRole: (...roles) => user !== null && roles.includes(user.role),
    }
  }, [user, loading, loggedOut, endSession, queryClient])

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

/** Acceso a la sesión desde cualquier componente: const { user, logout, hasRole } = useAuth() */
// eslint-disable-next-line react-refresh/only-export-components
export function useAuth() {
  const context = useContext(AuthContext)
  if (!context) throw new Error('useAuth debe usarse dentro de <AuthProvider>')
  return context
}
