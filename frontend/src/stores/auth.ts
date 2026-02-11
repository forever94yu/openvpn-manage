/**
 * 状态管理：维护全局状态。
 */
import { defineStore } from 'pinia'
import { login, logout, refreshToken, verify2fa } from '../api/auth'
import type { AxiosInstance } from 'axios'

interface AuthState {
  accessToken: string
  refreshToken: string
  challengeToken: string
  username: string
}

// 请求并获取业务数据。
function loadState(): AuthState {
  try {
    const raw = localStorage.getItem('openvpn-auth')
    if (!raw) {
      return { accessToken: '', refreshToken: '', challengeToken: '', username: '' }
    }
    return JSON.parse(raw) as AuthState
  } catch {
    return { accessToken: '', refreshToken: '', challengeToken: '', username: '' }
  }
}

// 获取当前状态存储。
export const useAuthStore = defineStore('auth', {
  state: (): AuthState => loadState(),
  getters: {
    isAuthed: (state) => !!state.accessToken
  },
  actions: {
    persist() {
      localStorage.setItem('openvpn-auth', JSON.stringify(this.$state))
    },
    async loginWithPassword(username: string, password: string) {
      const data = await login(username, password)
      this.challengeToken = data.challengeToken
      this.username = data.username
      this.persist()
    },
    async verifyTotp(totpCode: string) {
      const data = await verify2fa(this.challengeToken, totpCode)
      this.accessToken = data.accessToken
      this.refreshToken = data.refreshToken
      this.challengeToken = ''
      this.persist()
    },
    async tryRefresh(): Promise<boolean> {
      return this.tryRefreshWithClient(undefined)
    },
    async tryRefreshWithClient(client?: AxiosInstance): Promise<boolean> {
      if (!this.refreshToken) {
        return false
      }
      try {
        const data = await refreshToken(this.refreshToken, client)
        this.accessToken = data.accessToken
        this.refreshToken = data.refreshToken
        this.persist()
        return true
      } catch {
        return false
      }
    },
    async logoutAll() {
      try {
        await logout()
      } finally {
        this.clearAuth()
      }
    },
    clearAuth() {
      this.accessToken = ''
      this.refreshToken = ''
      this.challengeToken = ''
      this.username = ''
      this.persist()
    }
  }
})
