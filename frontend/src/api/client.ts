import axios, { type AxiosError, type InternalAxiosRequestConfig } from 'axios'
import { tokenStorage } from './tokenStorage'
import type { AuthResponse } from '../types'

const BASE_URL = import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080'

export const apiClient = axios.create({
  baseURL: BASE_URL,
})

// Attach the access token to every outgoing request automatically, so individual
// API calls never need to think about auth headers.
apiClient.interceptors.request.use((config) => {
  const token = tokenStorage.getAccessToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

// If a request fails with 401 (expired access token), try exactly once to use
// the refresh token to get a new pair, then replay the original request.
// If the refresh itself fails, the user is genuinely logged out - clear tokens
// and send them to login rather than looping forever.
let isRefreshing = false
let pendingRequests: Array<() => void> = []

apiClient.interceptors.response.use(
  (response) => response,
  async (error: AxiosError) => {
    const originalRequest = error.config as InternalAxiosRequestConfig & { _retry?: boolean }

    if (error.response?.status !== 401 || originalRequest._retry || originalRequest.url?.includes('/api/auth/')) {
      return Promise.reject(error)
    }

    if (isRefreshing) {
      // Another request already triggered a refresh - wait for it instead of
      // firing a second refresh call at the same time.
      return new Promise((resolve) => {
        pendingRequests.push(() => resolve(apiClient(originalRequest)))
      })
    }

    originalRequest._retry = true
    isRefreshing = true

    try {
      const refreshToken = tokenStorage.getRefreshToken()
      if (!refreshToken) throw new Error('No refresh token available')

      const { data } = await axios.post<AuthResponse>(`${BASE_URL}/api/auth/refresh`, { refreshToken })
      tokenStorage.setTokens(data.accessToken, data.refreshToken)

      pendingRequests.forEach((resolveWaiting) => resolveWaiting())
      pendingRequests = []

      return apiClient(originalRequest)
    } catch (refreshError) {
      tokenStorage.clear()
      window.location.href = '/login'
      return Promise.reject(refreshError)
    } finally {
      isRefreshing = false
    }
  }
)
