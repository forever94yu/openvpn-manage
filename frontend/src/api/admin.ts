/**
 * ??????????????
 */
import http from './http'

// ??????????
export async function updateMyUsername(username: string, currentPassword: string): Promise<void> {
  await http.put('/admin/me/username', { username, currentPassword })
}

// ?????????
export async function updateMyPassword(currentPassword: string, newPassword: string): Promise<void> {
  await http.put('/admin/me/password', { currentPassword, newPassword })
}
