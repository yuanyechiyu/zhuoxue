import { http } from './request'
import type { TagForm, TagVO } from '@/types/api'

/** 标签列表 —— GET /api/tag/list（当前用户的全部标签） */
export function listTags() {
  return http.get<TagVO[]>('/api/tag/list')
}

/** 标签详情 —— GET /api/tag/{id} */
export function getTag(id: number) {
  return http.get<TagVO>(`/api/tag/${id}`)
}

/** 创建标签 —— POST /api/tag（同一用户下名称不可重复，重复返回 400） */
export function createTag(data: TagForm) {
  return http.post<TagVO>('/api/tag', data)
}

/** 修改标签 —— PUT /api/tag/{id}（只传要改的字段，后端"传了才改"） */
export function updateTag(id: number, data: Partial<TagForm>) {
  return http.put<TagVO>(`/api/tag/${id}`, data)
}

/**
 * 删除标签 —— DELETE /api/tag/{id}
 * 注意：后端会同时清理该标签与错题的关联关系，删完标签，错题上的这个标签也会消失。
 */
export function deleteTag(id: number) {
  return http.delete<void>(`/api/tag/${id}`)
}
