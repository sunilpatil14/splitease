import { apiClient } from './client'
import type { AuthResponse } from '../types'

export const authApi = {
  register: (fullName: string, email: string, password: string) =>
    apiClient.post<AuthResponse>('/api/auth/register', { fullName, email, password }).then((r) => r.data),

  login: (email: string, password: string) =>
    apiClient.post<AuthResponse>('/api/auth/login', { email, password }).then((r) => r.data),

  me: () => apiClient.get('/api/users/me').then((r) => r.data),
}
