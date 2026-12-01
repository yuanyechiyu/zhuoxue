import { http } from './request'
import type {
  PageResult,
  ReviewQuestionDTO,
  ReviewQuestionVO,
  TagVO,
  WrongQuestionCreateDTO,
  WrongQuestionCreateVO,
  WrongQuestionDetailVO,
  WrongQuestionListVO,
  WrongQuestionQuery,
  WrongQuestionUpdateDTO
} from '@/types/api'

/** 分页查询错题 —— GET /api/wrong-questions（参数拼在 URL 上） */
export function pageWrongQuestions(query: WrongQuestionQuery) {
  return http.get<PageResult<WrongQuestionListVO>>('/api/wrong-questions', query)
}

/** 错题详情 —— GET /api/wrong-questions/{id} */
export function getWrongQuestion(id: number) {
  return http.get<WrongQuestionDetailVO>(`/api/wrong-questions/${id}`)
}

/** 新增错题 —— POST /api/wrong-questions（只需要题面，其余 AI 补全） */
export function createWrongQuestion(dto: WrongQuestionCreateDTO) {
  return http.post<WrongQuestionCreateVO>('/api/wrong-questions', dto)
}

/** 修改错题 —— PUT /api/wrong-questions/{id}（传了才改） */
export function updateWrongQuestion(id: number, dto: WrongQuestionUpdateDTO) {
  return http.put<string>(`/api/wrong-questions/${id}`, dto)
}

/** 删除错题 —— DELETE /api/wrong-questions/{id} */
export function deleteWrongQuestion(id: number) {
  return http.delete<string>(`/api/wrong-questions/${id}`)
}

/** 提交复习反馈 —— POST /api/wrong-questions/{id}/review */
export function reviewWrongQuestion(id: number, dto: ReviewQuestionDTO) {
  return http.post<ReviewQuestionVO>(`/api/wrong-questions/${id}/review`, dto)
}

/** 今日待复习 —— GET /api/wrong-questions/review/today */
export function pageTodayReview(pageNum = 1, pageSize = 10) {
  return http.get<PageResult<WrongQuestionListVO>>('/api/wrong-questions/review/today', {
    pageNum,
    pageSize
  })
}

/** 查询某道错题已打的标签 —— GET /api/wrong-questions/{id}/tags */
export function listQuestionTags(id: number) {
  return http.get<TagVO[]>(`/api/wrong-questions/${id}/tags`)
}

/** 给错题打标签 —— POST /api/wrong-questions/{id}/tags */
export function addQuestionTag(id: number, tagId: number) {
  return http.post<string>(`/api/wrong-questions/${id}/tags`, { tagId })
}

/** 取消错题标签 —— DELETE /api/wrong-questions/{id}/tags/{tagId} */
export function removeQuestionTag(id: number, tagId: number) {
  return http.delete<string>(`/api/wrong-questions/${id}/tags/${tagId}`)
}