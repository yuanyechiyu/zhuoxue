<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  deleteGeneratedQuestion,
  getGeneratedQuestion,
  pageGeneratedQuestions,
  updateGeneratedQuestion
} from '@/api/generate'
import { listChapters, listKnowledgePoints, listSubjects } from '@/api/knowledgeNode'
import { useUserStore } from '@/stores/user'
import type {
  GeneratedQuestionQuery,
  GeneratedQuestionUpdateDTO,
  GeneratedQuestionVO,
  KnowledgeNodeVO
} from '@/types/api'

const user = useUserStore()
const stage = computed(() => user.profile?.stage ?? '')

const loading = ref(false)

/** 题型选项：与录入错题页保持一致 */
const QUESTION_TYPES = ['选择题', '填空题', '判断题', '计算题', '解答题', '证明题', '应用题', '其他']
const rows = ref<GeneratedQuestionVO[]>([])
const total = ref(0)

const query = reactive<GeneratedQuestionQuery>({
  pageNum: 1,
  pageSize: 10,
  keyword: '',
  subject: '',
  questionType: '',
  knowledgeNodeId: undefined
})

/** 章节仅用于联动知识点下拉，不传给后端（后端只接受 knowledgeNodeId） */
const chapterName = ref('')

const subjectOptions = ref<KnowledgeNodeVO[]>([])
const chapterOptions = ref<KnowledgeNodeVO[]>([])
const pointOptions = ref<KnowledgeNodeVO[]>([])

/** 详情弹窗 */
const detailVisible = ref(false)
const detail = ref<GeneratedQuestionVO | null>(null)
const detailLoading = ref(false)
/** 详情弹窗内的答案折叠状态，与其他出题弹窗保持一致 */
const detailShowAnswer = ref(false)

/** 编辑弹窗 */
const editVisible = ref(false)
const editSaving = ref(false)
const editForm = reactive<GeneratedQuestionUpdateDTO & { id?: number }>({
  id: undefined,
  questionType: '',
  difficulty: undefined,
  content: '',
  answer: '',
  analysis: ''
})

async function loadSubjects() {
  if (!stage.value) return
  subjectOptions.value = await listSubjects(stage.value)
}

async function loadChapters() {
  if (!stage.value || !query.subject) {
    chapterOptions.value = []
    return
  }
  chapterOptions.value = await listChapters(stage.value, query.subject)
}

async function loadPoints() {
  if (!stage.value || !query.subject || !chapterName.value) {
    pointOptions.value = []
    return
  }
  pointOptions.value = await listKnowledgePoints(stage.value, query.subject, chapterName.value)
}

/** 换学科：章节、知识点、已选知识点都要重置 */
async function onSubjectChange() {
  chapterName.value = ''
  query.knowledgeNodeId = undefined
  pointOptions.value = []
  await loadChapters()
}

/** 换章节：已选知识点重置并重拉 */
async function onChapterChange() {
  query.knowledgeNodeId = undefined
  await loadPoints()
}

/** 去掉空值，避免把空字符串当成筛选条件发给后端 */
function cleanQuery(): GeneratedQuestionQuery {
  const result: GeneratedQuestionQuery = {
    pageNum: query.pageNum,
    pageSize: query.pageSize
  }
  if (query.keyword) result.keyword = query.keyword
  if (query.subject) result.subject = query.subject
  if (query.questionType) result.questionType = query.questionType
  if (query.knowledgeNodeId) result.knowledgeNodeId = query.knowledgeNodeId
  return result
}

async function load() {
  loading.value = true
  try {
    const page = await pageGeneratedQuestions(cleanQuery())
    rows.value = page.records
    total.value = page.total
  } finally {
    loading.value = false
  }
}

function search() {
  query.pageNum = 1
  load()
}

function reset() {
  query.keyword = ''
  query.subject = ''
  query.questionType = ''
  query.knowledgeNodeId = undefined
  chapterName.value = ''
  chapterOptions.value = []
  pointOptions.value = []
  query.pageNum = 1
  load()
}

/** LocalDateTime 是 ISO 字符串，这里只截到分钟 */
function formatTime(value: string | null) {
  if (!value) return '—'
  return value.replace('T', ' ').slice(0, 16)
}

async function openDetail(row: GeneratedQuestionVO) {
  detailVisible.value = true
  detailLoading.value = true
  detail.value = null
  detailShowAnswer.value = false
  try {
    detail.value = await getGeneratedQuestion(row.id)
  } finally {
    detailLoading.value = false
  }
}

function openEdit(row: GeneratedQuestionVO) {
  editForm.id = row.id
  editForm.questionType = row.questionType ?? ''
  editForm.difficulty = row.difficulty ?? undefined
  editForm.content = row.content
  editForm.answer = row.answer ?? ''
  editForm.analysis = row.analysis ?? ''
  editVisible.value = true
}

async function saveEdit() {
  if (!editForm.id) return
  if (!editForm.content || !editForm.content.trim()) {
    ElMessage.warning('题目内容不能为空')
    return
  }
  editSaving.value = true
  try {
    const dto: GeneratedQuestionUpdateDTO = {
      questionType: editForm.questionType || undefined,
      difficulty: editForm.difficulty ?? undefined,
      content: editForm.content,
      answer: editForm.answer ?? '',
      analysis: editForm.analysis ?? ''
    }
    await updateGeneratedQuestion(editForm.id, dto)
    ElMessage.success('修改成功')
    editVisible.value = false
    await load()
  } finally {
    editSaving.value = false
  }
}

async function onDelete(row: GeneratedQuestionVO) {
  const ok = await ElMessageBox.confirm('删除后无法恢复，确定删除这道生成题吗？', '删除生成题', {
    type: 'warning',
    confirmButtonText: '删除',
    cancelButtonText: '取消'
  }).catch(() => false)
  if (!ok) return

  await deleteGeneratedQuestion(row.id)
  ElMessage.success('已删除')
  await load()
}

onMounted(async () => {
  if (!user.profile) {
    await user.loadProfile().catch(() => {})
  }
  await loadSubjects().catch(() => ElMessage.warning('学科列表加载失败'))
  load()
})
</script>

<template>
  <div class="page-card">
    <!-- 筛选区 -->
    <el-form :inline="true" class="filter">
      <el-form-item label="关键词">
        <el-input
          v-model="query.keyword"
          placeholder="题目内容"
          clearable
          style="width: 200px"
          @keyup.enter="search"
        />
      </el-form-item>

      <el-form-item label="学科">
        <el-select
          v-model="query.subject"
          placeholder="全部"
          clearable
          style="width: 130px"
          @change="onSubjectChange"
        >
          <el-option
            v-for="item in subjectOptions"
            :key="item.id"
            :label="item.name"
            :value="item.name"
          />
        </el-select>
      </el-form-item>

      <el-form-item label="章节">
        <el-select
          v-model="chapterName"
          placeholder="全部"
          clearable
          :disabled="!query.subject"
          style="width: 150px"
          @change="onChapterChange"
        >
          <el-option
            v-for="item in chapterOptions"
            :key="item.id"
            :label="item.name"
            :value="item.name"
          />
        </el-select>
      </el-form-item>

      <el-form-item label="知识点">
        <el-select
          v-model="query.knowledgeNodeId"
          placeholder="全部"
          clearable
          :disabled="!chapterName"
          style="width: 170px"
        >
          <el-option
            v-for="item in pointOptions"
            :key="item.id"
            :label="item.name"
            :value="item.id"
          />
        </el-select>
      </el-form-item>

      <el-form-item label="题型">
        <el-select v-model="query.questionType" placeholder="全部" clearable style="width: 120px">
          <el-option v-for="t in QUESTION_TYPES" :key="t" :label="t" :value="t" />
        </el-select>
      </el-form-item>

      <el-form-item>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </el-form-item>
    </el-form>

    <!-- 表格 -->
    <el-table v-loading="loading" :data="rows" stripe style="width: 100%">
      <el-table-column prop="content" label="题目" min-width="300" show-overflow-tooltip />
      <el-table-column prop="knowledgeNodeName" label="知识点" width="150" show-overflow-tooltip />
      <el-table-column prop="subject" label="学科" width="90" />
      <el-table-column prop="questionType" label="题型" width="100" />
      <el-table-column label="难度" width="80">
        <template #default="{ row }">{{ row.difficulty ?? '—' }}</template>
      </el-table-column>
      <el-table-column label="AI 自检" width="100">
        <template #default="{ row }">
          <el-tag v-if="row.verified === 1" type="success" size="small">通过</el-tag>
          <el-tag v-else type="warning" size="small">未通过</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="生成时间" width="170">
        <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="170" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openDetail(row)">详情</el-button>
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button link type="danger" @click="onDelete(row)">删除</el-button>
        </template>
      </el-table-column>

      <template #empty>
        <el-empty description="还没有生成过题目，去错题详情点「再练一题」试试" />
      </template>
    </el-table>

    <!-- 分页 -->
    <div class="pager">
      <el-pagination
        v-model:current-page="query.pageNum"
        v-model:page-size="query.pageSize"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next, jumper"
        background
        @current-change="load"
        @size-change="search"
      />
    </div>

    <!-- 详情弹窗 -->
    <el-dialog v-model="detailVisible" title="生成题目详情" width="720px" top="8vh">
      <div v-loading="detailLoading">
        <template v-if="detail">
          <div class="meta">
            <el-tag v-if="detail.subject" size="small">{{ detail.subject }}</el-tag>
            <el-tag v-if="detail.knowledgeNodeName" size="small" type="success" effect="plain">
              {{ detail.knowledgeNodeName }}
            </el-tag>
            <el-tag v-if="detail.questionType" size="small" type="info">
              {{ detail.questionType }}
            </el-tag>
            <el-tag v-if="detail.difficulty" size="small" type="info">
              难度 {{ detail.difficulty }}/5
            </el-tag>
            <el-tag v-if="detail.verified === 1" size="small" type="success">AI 自检通过</el-tag>
            <el-tag v-else size="small" type="warning">AI 自检未通过</el-tag>
          </div>

          <p v-if="detail.verified !== 1 && detail.verifyNote" class="verify-note">
            {{ detail.verifyNote }}
          </p>

          <h4 class="label">题目</h4>
          <div class="content">{{ detail.content }}</div>

          <div class="answer-head">
            <h4 class="label" style="margin: 0">答案与解析</h4>
            <el-button v-if="!detailShowAnswer" link type="primary" @click="detailShowAnswer = true">
              先自己做，再看答案
            </el-button>
            <el-button v-else link type="primary" @click="detailShowAnswer = false">收起答案</el-button>
          </div>

          <template v-if="detailShowAnswer">
            <h4 class="label">答案</h4>
            <div class="content answer">{{ detail.answer || '—' }}</div>

            <h4 class="label">解析</h4>
            <div class="content analysis">{{ detail.analysis || '—' }}</div>
          </template>
          <div v-else class="hidden-answer">答案已折叠</div>
        </template>
      </div>
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <!-- 编辑弹窗 -->
    <el-dialog v-model="editVisible" title="编辑生成题目" width="720px" top="8vh">
      <el-form label-width="72px">
        <el-form-item label="题型">
          <el-select v-model="editForm.questionType" placeholder="请选择题型" style="width: 200px">
            <el-option v-for="t in QUESTION_TYPES" :key="t" :label="t" :value="t" />
          </el-select>
        </el-form-item>
        <el-form-item label="难度">
          <el-input-number v-model="editForm.difficulty" :min="1" :max="5" />
        </el-form-item>
        <el-form-item label="题目">
          <el-input v-model="editForm.content" type="textarea" :rows="4" />
        </el-form-item>
        <el-form-item label="答案">
          <el-input v-model="editForm.answer" type="textarea" :rows="3" />
        </el-form-item>
        <el-form-item label="解析">
          <el-input v-model="editForm.analysis" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" :loading="editSaving" @click="saveEdit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.filter { margin-bottom: 4px; }
.pager { display: flex; justify-content: flex-end; margin-top: 16px; }
.meta { display: flex; gap: 6px; flex-wrap: wrap; margin-bottom: 10px; }
.verify-note {
  margin: 0 0 12px;
  padding: 8px 12px;
  background: #fdf6ec;
  border-radius: 6px;
  font-size: 12.5px;
  color: #b88230;
}
.label { font-size: 14px; margin: 16px 0 8px; }
.content {
  background: #f8fafc;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  padding: 14px 16px;
  line-height: 1.85;
  white-space: pre-wrap;
}
.answer { border-color: #d9ecff; background: #f4f9ff; }
.analysis { margin-top: 10px; }
.answer-head { display: flex; align-items: center; justify-content: space-between; margin: 16px 0 8px; }
.hidden-answer {
  border: 1px dashed #dcdfe6;
  border-radius: 8px;
  padding: 22px;
  text-align: center;
  color: #c0c4cc;
  font-size: 13px;
}
</style>