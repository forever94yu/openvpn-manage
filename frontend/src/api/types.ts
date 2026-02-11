/**
 * 接口封装：提供前端请求方法。
 */
export interface PageResponse<T> {
  content: T[]
  totalElements: number
  totalPages: number
  page: number
  size: number
}

// 定义类型约束。
export type UserStatus = 'ACTIVE' | 'EXPIRED' | 'REVOKED'

// 列表项数据结构。
export interface UserItem {
  id: number
  username: string
  displayName: string
  status: UserStatus
  createdAt: string
  expiresAt: string
  rotationDay: number
  lastRotatedAt?: string
  remark?: string
}

// 业务数据结构定义。
export interface DashboardSummary {
  totalUsers: number
  activeUsers: number
  expiresIn7Days: number
  expiresIn30Days: number
  todayRotationTasks: number
}

// 列表项数据结构。
export interface AuditItem {
  id: number
  actor: string
  action: string
  targetType: string
  targetId: string
  ip: string
  ua: string
  result: string
  createdAt: string
  metadataJson: string
}
