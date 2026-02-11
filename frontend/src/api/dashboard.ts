/**
 * 接口封装：提供前端请求方法。
 */
import http, { type ApiResponse } from './http'
import type { DashboardSummary } from './types'

// 请求并获取数据。
export async function getDashboardSummary(): Promise<DashboardSummary> {
  const { data } = await http.get<ApiResponse<DashboardSummary>>('/dashboard/summary')
  return data.data
}
