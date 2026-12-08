import { createContext, useContext, useEffect, useState, type ReactNode } from 'react'
import { authApi } from '../api/auth'
import { tokenStorage } from '../api/tokenStorage'
import type { User } from '../types'

interface AuthContextValue {
  user: User | null
  isLoading: boolean
  login: (email: string, password: string) => Promise<void>
  register: (fullName: string, email: string, password: string) => Promise<void>
  logout: () => void
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined)

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null)
  const [isLoading, setIsLoading] = useState(true)

  // On first load, if we already have tokens stored (e.g. page refresh), trust
  // them rather than forcing a fresh login every time the tab reopens.
  useEffect(() => {
    const accessToken = tokenStorage.getAccessToken()
    if (!accessToken) {
      setIsLoading(false)
      return
    }
    authApi
      .me()
      .then((me) => setUser(me))
      .catch(() => tokenStorage.clear())
      .finally(() => setIsLoading(false))
  }, [])

  async function login(email: string, password: string) {
    const response = await authApi.login(email, password)
    tokenStorage.setTokens(response.accessToken, response.refreshToken)
    setUser(response.user)
  }

  async function register(fullName: string, email: string, password: string) {
    const response = await authApi.register(fullName, email, password)
    tokenStorage.setTokens(response.accessToken, response.refreshToken)
    setUser(response.user)
  }

  function logout() {
    tokenStorage.clear()
    setUser(null)
  }

  return (
    <AuthContext.Provider value={{ user, isLoading, login, register, logout }}>{children}</AuthContext.Provider>
  )
}

export function useAuth() {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth must be used within AuthProvider')
  return ctx
}
