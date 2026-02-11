/**
 * 接口封装：提供前端请求方法。
 */
import axios from 'axios'
import { useAuthStore } from '../stores/auth'

// 接口响应数据结构。
export interface ApiResponse<T> {
  success: boolean
  message: string
  data: T
  timestamp: string
}

// 页面状态数据。
const http = axios.create({
  baseURL: '/api',
  timeout: 10000
})

// 页面状态数据。
const refreshClient = axios.create({
  baseURL: '/api',
  timeout: 10000
})

let refreshingPromise: Promise<boolean> | null = null

http.interceptors.request.use((config) => {
  const authStore = useAuthStore()
  if (authStore.accessToken) {
    config.headers.Authorization = `Bearer ${authStore.accessToken}`
  }
  return config
})

http.interceptors.response.use(
  (response) => response,
  async (error) => {
    const originalRequest = error.config
    const status = error.response?.status
    const requestUrl: string = originalRequest?.url ?? ''

    if (status === 401 && requestUrl.includes('/auth/refresh')) {
      const authStore = useAuthStore()
      authStore.clearAuth()
      return Promise.reject(error)
    }

    if (status === 401 && !originalRequest?._retry) {
      originalRequest._retry = true
      const authStore = useAuthStore()

      if (!refreshingPromise) {
        refreshingPromise = authStore.tryRefreshWithClient(refreshClient)
      }
      const refreshed = await refreshingPromise.finally(() => {
        refreshingPromise = null
      })

      if (refreshed && originalRequest) {
        originalRequest.headers = originalRequest.headers || {}
        originalRequest.headers.Authorization = `Bearer ${authStore.accessToken}`
        return http.request(originalRequest)
      }

      authStore.clearAuth()
    }
    return Promise.reject(error)
  }
)

export default http
