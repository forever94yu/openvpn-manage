/**
 * 接口封装：提供前端请求方法。
 */
import http, { type ApiResponse } from './http'
import type { AxiosInstance } from 'axios'

// 接口响应数据结构。
export interface LoginResponse {
  challengeToken: string
  username: string
  challengeExpiresInSeconds: number
}

// 接口响应数据结构。
export interface TokenResponse {
  accessToken: string
  refreshToken: string
  accessExpiresInSeconds: number
  refreshExpiresInSeconds: number
  tokenType: string
}

// 处理登录与鉴权流程。
export async function login(username: string, password: string): Promise<LoginResponse> {
  const { data } = await http.post<ApiResponse<LoginResponse>>('/auth/login', {
    username,
    password
  })
  return data.data
}

// 处理登录与鉴权流程。
export async function verify2fa(challengeToken: string, totpCode: string): Promise<TokenResponse> {
  const { data } = await http.post<ApiResponse<TokenResponse>>('/auth/2fa/verify', {
    challengeToken,
    totpCode
  })
  return data.data
}

// 处理登录与鉴权流程。
export async function refreshToken(refreshToken: string, client?: AxiosInstance): Promise<TokenResponse> {
  const requester = client ?? http
  const { data } = await requester.post<ApiResponse<TokenResponse>>('/auth/refresh', { refreshToken })
  return data.data
}

// 处理登录与鉴权流程。
export async function logout(): Promise<void> {
  await http.post('/auth/logout')
}
