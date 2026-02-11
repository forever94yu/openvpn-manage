/**
 * 接口封装：提供前端请求方法。
 */
import http, { type ApiResponse } from './http'
import type { PageResponse } from './types'

// 列表项数据结构。
export interface DownloadRecordItem {
  id: number
  userId: number
  username: string
  profileId: number
  certCn: string
  createdByAdmin: string
  tokenCreatedAt: string
  expiresAt: string
  usedAt?: string
  clientIp?: string
  status: 'UNUSED' | 'USED' | 'EXPIRED'
}

// 请求并获取数据。
export async function getDownloadRecords(page: number, size: number): Promise<PageResponse<DownloadRecordItem>> {
  const { data } = await http.get<ApiResponse<PageResponse<DownloadRecordItem>>>('/download-records', {
    params: { page, size }
  })
  return data.data
}
