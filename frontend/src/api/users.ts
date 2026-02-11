/**
 * 接口封装：提供前端请求方法。
 */
import http, { type ApiResponse } from './http'
import type { PageResponse, UserItem, UserStatus } from './types'

// 接口请求参数结构。
export interface CreateUserPayload {
  username: string
  displayName: string
  expiresAt: string
  rotationDay: number
  remark?: string
}

// 接口请求参数结构。
export interface UpdateUserPayload {
  expiresAt?: string
  status?: UserStatus
  remark?: string
}

// 请求并获取数据。
export async function getUsers(params: {
  page: number
  size: number
  keyword?: string
  status?: UserStatus
}): Promise<PageResponse<UserItem>> {
  const { data } = await http.get<ApiResponse<PageResponse<UserItem>>>('/users', { params })
  return data.data
}

// 创建新数据。
export async function createUser(payload: CreateUserPayload): Promise<void> {
  await http.post('/users', payload)
}

// 更新已有数据。
export async function updateUser(id: number, payload: UpdateUserPayload): Promise<void> {
  await http.put(`/users/${id}`, payload)
}

// 删除用户（危险操作）。
export async function deleteUser(id: number): Promise<void> {
  await http.delete(`/users/${id}`)
}

// 删除或失效数据。
export async function revokeUser(id: number, reason: string): Promise<void> {
  await http.post(`/users/${id}/revoke`, { reason })
}

// 执行证书轮换操作。
export async function rotateUser(id: number): Promise<void> {
  await http.post(`/users/${id}/rotate`)
}

// 接口响应数据结构。
export interface DownloadTokenResponse {
  token: string
  url: string
  expiresAt: string
}

// 创建新数据。
export async function createDownloadToken(id: number): Promise<DownloadTokenResponse> {
  const { data } = await http.post<ApiResponse<DownloadTokenResponse>>(`/users/${id}/download-token`)
  return data.data
}
