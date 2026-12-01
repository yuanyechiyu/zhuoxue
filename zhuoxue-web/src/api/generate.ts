import { http } from './request'
import type {
  GeneratedQuestionQuery,
  GeneratedQuestionSaveDTO,
  GeneratedQuestionUpdateDTO,
  GeneratedQuestionVO,
  PageResult
} from '@/types/api'

/**
 * AI 生成接口专用超时。
 *
 * 后端调 AI 的读超时是 60 秒（application.yaml: ai.read-timeout-seconds），
 * 而我们全局只给了 30 秒。生成一道题可能跑 20~40 秒，
 * 如果沿用全局超时，会出现"前端报超时、后端其实生成成功并入库"的尴尬情况。
 */
const AI_TIMEOUT = 90000

/** 由错题生成相似题（只生成不入库，用户确认后需再调 saveGeneratedQuestion） —— POST /api/generate/fromWrongQuestion/{id} */
export function generateByWrongQuestion(wrongQuestionId: number) {
  return http.post<GeneratedQuestionVO>(
    `/api/generate/fromWrongQuestion/${wrongQuestionId}`,
    {},
    { timeout: AI_TIMEOUT }
  )
}

/** 用户确认后保存生成题 —— POST /api/generate/save */
export function saveGeneratedQuestion(dto: GeneratedQuestionSaveDTO) {
  return http.post<GeneratedQuestionVO>('/api/generate/save', dto)
}

/** 由知识点随机出题（只生成不入库，用户确认后需再调 saveGeneratedQuestion） —— POST /api/generate/fromKnowledgeNode/{id} */
export function generateByKnowledgeNode(
  knowledgeNodeId: number,
  params?: { questionType?: string; difficulty?: number }
) {
  return http.post<GeneratedQuestionVO>(
    `/api/generate/fromKnowledgeNode/${knowledgeNodeId}`,
    {},
    { timeout: AI_TIMEOUT, params }
  )
}

/** 分页查询当前用户生成过的题目 —— GET /api/generate */
export function pageGeneratedQuestions(query: GeneratedQuestionQuery) {
  return http.get<PageResult<GeneratedQuestionVO>>('/api/generate', query)
}

/** 生成题目详情 —— GET /api/generate/{id} */
export function getGeneratedQuestion(id: number) {
  return http.get<GeneratedQuestionVO>(`/api/generate/${id}`)
}

/** 修改生成题目 —— PUT /api/generate/{id}（传了才改） */
export function updateGeneratedQuestion(id: number, dto: GeneratedQuestionUpdateDTO) {
  return http.put<string>(`/api/generate/${id}`, dto)
}

/** 删除生成题目 —— DELETE /api/generate/{id} */
export function deleteGeneratedQuestion(id: number) {
  return http.delete<string>(`/api/generate/${id}`)
}
