/**
 * 与后端 zhuoxue-api 的 DTO / VO 一一对应。
 * 命名保持完全一致，方便两边对照排查。
 */

/** 统一响应结构，对应 com.zhuoxue.api.common.R */
export interface R<T> {
  code: number    // 200 成功；400 参数错误；401 未登录；404 不存在；429 太频繁；500 服务器异常
  message: string
  data: T
}

/** 通用分页结构，对应 com.zhuoxue.api.common.PageResult */
export interface PageResult<T> {
  records: T[]
  total: number
  pageNum: number
  pageSize: number
}

/** 个人资料，对应 UserVO */
export interface UserVO {
  phone: string
  nickname: string
  avatarUrl: string | null
  stage: string | null
}

/** 登录表单，对应 PasswordLoginDTO */
export interface LoginForm {
  phone: string
  password: string
}

/** 短信登录表单，对应 SmsLoginDTO */
export interface SmsLoginForm {
  phone: string
  code: string
}

/** 注册表单，对应 RegisterDTO */
export interface RegisterForm {
  phone: string
  password: string
  code: string
  stage: string
}

/** 学段可选值，对应后端 UserStages.ALL */
export const STAGES = ['小学', '初中', '高中', '大学', '成人/职业'] as const
export type Stage = (typeof STAGES)[number]

/** 掌握状态，对应后端枚举值 */
export type MasteryStatus = 'UNMASTERED' | 'VAGUE' | 'MASTERED'

/** AI 分析状态 */
export type AiStatus = 'PENDING' | 'PROCESSING' | 'SUCCESS' | 'FAILED'

/** 复习反馈，只能是这三个 */
export type ReviewResult = 'REMEMBER' | 'VAGUE' | 'FORGET'

/** 错题列表项，对应 WrongQuestionListVO */
export interface WrongQuestionListVO {
  id: number
  knowledgeNodeId: number | null
  subject: string | null
  stage: string | null
  questionType: string
  difficulty: number
  content: string
  aiStatus: AiStatus
  masteryStatus: MasteryStatus
  reviewStage: number
  nextReviewTime: string | null   // LocalDateTime → ISO 字符串
  source: string | null
  createTime: string
  updateTime: string
}

/** 错题详情，比列表多出 AI 结果与统计字段 */
export interface WrongQuestionDetailVO extends WrongQuestionListVO {
  userId: number
  knowledgeNodeName: string | null
  myAnswer: string | null
  correctAnswer: string | null
  errorReason: string | null
  aiAnalysis: string | null
  aiSolution: string | null
  streak: number
  reviewCount: number
  correctCount: number
  wrongCount: number
  lastReviewTime: string | null
}

/** 新增错题的返回结构当前与详情一致，用别名避免重复维护 */
export type WrongQuestionCreateVO = WrongQuestionDetailVO

/** 新增错题入参，对应 WrongQuestionCreateDTO（除题面外都可选，不传则交给 AI 补全） */
export interface WrongQuestionCreateDTO {
  content: string
  myAnswer?: string
  /** 题型，不传由 AI 判断 */
  questionType?: string
  /** 学科，手动选择知识点时会自动带上 */
  subject?: string
  /** 手动选择的知识点 id（level=3 叶子节点），不传由 AI 匹配 */
  knowledgeNodeId?: number
  /** 标签 id 列表，只绑定当前用户自己的标签 */
  tagIds?: number[]
  correctAnswer?: string
  errorReason?: string
}

/** 修改错题入参，对应 WrongQuestionUpdateDTO（传了才改） */
export interface WrongQuestionUpdateDTO {
  questionType?: string
  content?: string
  myAnswer?: string
  errorReason?: string
}

/** 分页查询入参，对应 WrongQuestionQueryDTO */
export interface WrongQuestionQuery {
  pageNum?: number
  pageSize?: number
  subject?: string
  stage?: string
  knowledgeNodeId?: number
  /** 章节名称，需配合 subject/stage 使用 */
  chapter?: string
  /** 知识点名称，需配合 subject/stage 使用 */
  knowledgePoint?: string
  /** 难度 1~5 */
  difficulty?: number
  /** 录入时间起，格式 yyyy-MM-dd HH:mm:ss */
  startTime?: string
  /** 录入时间止，格式 yyyy-MM-dd HH:mm:ss */
  endTime?: string
  masteryStatus?: MasteryStatus
  questionType?: string
  keyword?: string
  orderBy?: 'updateTime' | 'nextReviewTime' | 'createTime'
}

/** 复习入参，对应 ReviewQuestionDTO */
export interface ReviewQuestionDTO {
  result: ReviewResult
  remark?: string
}

/** 复习结果，对应 ReviewQuestionVO */
export interface ReviewQuestionVO {
  questionId: number
  result: ReviewResult
  masteryBefore: MasteryStatus
  masteryAfter: MasteryStatus
  reviewStage: number
  streak: number
  reviewCount: number
  intervalDays: number
  lastReviewTime: string
  nextReviewTime: string
}

/** 标签，对应 TagVO */
export interface TagVO {
  id: number
  name: string
  color: string | null
  createTime: string
}

/** 标签表单，对应 TagDTO（创建与修改共用） */
export interface TagForm {
  name: string
  color: string
}

/* ==================== 以下是作业新增的类型 ==================== */

/** 头像上传返回，对应 AvatarUploadVO */
export interface AvatarUploadVO {
  /** 可直接放进 <img src> 的完整地址 */
  avatarUrl: string
  /** MinIO 中的对象键，例如 avatar/1/xxx.png */
  objectKey: string
}

/** AI 生成的相似题，对应 GeneratedQuestionVO */
export interface GeneratedQuestionVO {
  /** 生成题目记录 id */
  id: number
  /** 来源错题 id；按知识点生成时为 null */
  sourceQuestionId: number | null
  knowledgeNodeId: number | null
  /** 知识点名称（后端按 knowledgeNodeId 关联查询） */
  knowledgeNodeName: string | null
  subject: string | null
  stage: string | null
  questionType: string | null
  /** 难度 1-5 */
  difficulty: number | null
  /** 题干 */
  content: string
  /** 参考答案 */
  answer: string | null
  /** 解析 */
  analysis: string | null
  /** AI 自校验结果：1 通过，0 未通过（后端是 Integer，不是 boolean） */
  verified: number
  /** 校验说明：未通过时会写明原因 */
  verifyNote: string | null
  /** 生成时间 */
  createTime: string | null
}

/** 生成题目分页查询入参，对应 GeneratedQuestionQueryDTO */
export interface GeneratedQuestionQuery {
  pageNum?: number
  pageSize?: number
  subject?: string
  questionType?: string
  knowledgeNodeId?: number
  keyword?: string
}

/** 生成题目修改入参，对应 GeneratedQuestionUpdateDTO（传了才改） */
export interface GeneratedQuestionUpdateDTO {
  questionType?: string
  difficulty?: number
  content?: string
  answer?: string
  analysis?: string
}

/** 保存生成题入参，对应 GeneratedQuestionSaveDTO（用户点击保存时才入库） */
export interface GeneratedQuestionSaveDTO {
  /** 来源错题 id，后端用它反查知识点/学科/学段并校验归属；按知识点出题时为空 */
  sourceQuestionId?: number | null
  /** 知识点 id：按知识点随机出题时使用，与 sourceQuestionId 二选一 */
  knowledgeNodeId?: number | null
  questionType?: string | null
  difficulty?: number | null
  content: string
  answer?: string | null
  analysis?: string | null
  verified?: number | null
  verifyNote?: string | null
}

/** 知识点节点，对应 KnowledgeNodeVO */
export interface KnowledgeNodeVO {
  id: number
  parentId: number
  stage: string
  subject: string
  name: string
  /** 1 学科 / 2 章节 / 3 知识点 */
  level: number
  /** 0 表示系统预置（只读），其他为个人创建 */
  userId: number
  /** 后端 isSystem() 序列化而来，等价于 userId === 0 */
  system: boolean
  createdTime: string | null
}

/** 新建知识点返回，对应 KnowledgeNodeCreateVO */
export interface KnowledgeNodeCreateVO {
  id: number
  parentId: number
  stage: string
  subject: string
  name: string
  level: number
  createdTime: string | null
}

/** 新建知识点入参，对应 KnowledgeNodeCreateDTO */
export interface KnowledgeNodeCreateDTO {
  parentId: number
  stage: string
  subject: string
  name: string
  level: number
}

/** 修改知识点入参，对应 KnowledgeNodeUpdateDTO（只能改名） */
export interface KnowledgeNodeUpdateDTO {
  name: string
}