import { http } from './request'
import type {
  KnowledgeNodeCreateDTO,
  KnowledgeNodeCreateVO,
  KnowledgeNodeUpdateDTO,
  KnowledgeNodeVO
} from '@/types/api'

/** 学科列表（level=1） */
export function listSubjects(stage: string) {
  return http.get<KnowledgeNodeVO[]>('/api/knowledgeNode/subjects', { stage })
}

/** 章节列表（level=2），按学科名筛选 */
export function listChapters(stage: string, subject: string) {
  return http.get<KnowledgeNodeVO[]>('/api/knowledgeNode/chapters', { stage, subject })
}

/** 知识点列表（level=3），按学科名 + 章节名筛选 */
export function listKnowledgePoints(stage: string, subject: string, chapter: string) {
  return http.get<KnowledgeNodeVO[]>('/api/knowledgeNode/points', { stage, subject, chapter })
}

/** 新建知识点节点（学科 / 章节 / 知识点） */
export function createKnowledgeNode(data: KnowledgeNodeCreateDTO) {
  return http.post<KnowledgeNodeCreateVO>('/api/knowledgeNode', data)
}

/** 重命名（仅允许改自己创建的节点） */
export function updateKnowledgeNode(id: number, data: KnowledgeNodeUpdateDTO) {
  return http.put<string>(`/api/knowledgeNode/${id}`, data)
}

/** 删除（仅允许删自己创建的节点，且无子节点、无错题引用） */
export function deleteKnowledgeNode(id: number) {
  return http.delete<string>(`/api/knowledgeNode/${id}`)
}
