/**
 * 接口封装：提供前端请求方法。
 */
import http, { type ApiResponse } from './http'
import type { AuditItem, PageResponse } from './types'

// 请求并获取数据。
export async function getAuditLogs(page: number, size: number): Promise<PageResponse<AuditItem>> {
  const { data } = await http.get<ApiResponse<PageResponse<AuditItem>>>('/audit-logs', {
    params: { page, size }
  })
  return data.data
}
