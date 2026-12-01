import { http } from './request'
import type { UserVO } from '@/types/api'

/** 查询个人资料 —— GET /api/user/profile */
export function getProfile() {
  return http.get<UserVO>('/api/user/profile')
}

/** 修改个人资料 —— PUT /api/user/profile（只传要改的字段） */
export function updateProfile(data: Partial<Pick<UserVO, 'nickname' | 'avatarUrl' | 'stage'>>) {
  return http.put<string>('/api/user/profile', data)
}