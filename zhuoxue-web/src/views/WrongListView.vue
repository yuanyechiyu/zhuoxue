<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { listChapters, listKnowledgePoints, listSubjects } from '@/api/knowledgeNode'
import { pageWrongQuestions } from '@/api/wrongQuestion'
import { useUserStore } from '@/stores/user'
import type {
  KnowledgeNodeVO,
  MasteryStatus,
  WrongQuestionListVO,
  WrongQuestionQuery
} from '@/types/api'

const router = useRouter()
const user = useUserStore()
const stage = computed(() => user.profile?.stage ?? '')

const loading = ref(false)
const rows = ref<WrongQuestionListVO[]>([])
const total = ref(0)

// 查询条件：和路由无关，所以放本地 reactive
const query = reactive<WrongQuestionQuery>({
  pageNum: 1,
  pageSize: 10,
  keyword: '',
  subject: '',
  chapter: '',
  knowledgePoint: '',
  difficulty: undefined,
  masteryStatus: undefined
})

// 录入时间区间，交给 el-date-picker 管理
const timeRange = ref<[string, string] | null>(null)

// 级联下拉数据
const subjectOptions = ref<KnowledgeNodeVO[]>([])
const chapterOptions = ref<KnowledgeNodeVO[]>([])
const pointOptions = ref<KnowledgeNodeVO[]>([])

const MASTERY_TEXT: Record<MasteryStatus, string> = {
  UNMASTERED: '未掌握',
  VAGUE: '模糊',
  MASTERED: '已掌握'
}
const MASTERY_TYPE: Record<MasteryStatus, 'danger' | 'warning' | 'success'> = {
  UNMASTERED: 'danger',
  VAGUE: 'warning',
  MASTERED: 'success'
}

/**
 * 表格插槽里的 row 是 any（el-table 的泛型推不出来），
 * 直接用 Record[any] 索引会触发 TS7053。包一层函数把类型收回来。
 */
function masteryText(status: MasteryStatus) {
  return MASTERY_TEXT[status]
}

function masteryType(status: MasteryStatus) {
  return MASTERY_TYPE[status]
}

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
  if (!stage.value || !query.subject || !query.chapter) {
    pointOptions.value = []
    return
  }
  pointOptions.value = await listKnowledgePoints(stage.value, query.subject, query.chapter)
}

/** 换学科：章节和知识点都要重新选 */
async function onSubjectChange() {
  query.chapter = ''
  query.knowledgePoint = ''
  pointOptions.value = []
  await loadChapters()
}

/** 换章节：知识点重新选 */
async function onChapterChange() {
  query.knowledgePoint = ''
  await loadPoints()
}

/** 去掉空值，避免把空字符串当成筛选条件发给后端 */
function cleanQuery(): WrongQuestionQuery {
  const result: WrongQuestionQuery = {
    pageNum: query.pageNum,
    pageSize: query.pageSize
  }
  if (query.keyword) result.keyword = query.keyword
  if (stage.value) result.stage = stage.value
  if (query.subject) result.subject = query.subject
  if (query.chapter) result.chapter = query.chapter
  if (query.knowledgePoint) result.knowledgePoint = query.knowledgePoint
  if (query.difficulty) result.difficulty = query.difficulty
  if (query.masteryStatus) result.masteryStatus = query.masteryStatus
  if (timeRange.value && timeRange.value.length === 2) {
    result.startTime = timeRange.value[0]
    result.endTime = timeRange.value[1]
  }
  return result
}

async function load() {
  loading.value = true
  try {
    const page = await pageWrongQuestions(cleanQuery())
    rows.value = page.records
    total.value = page.total
  } finally {
    loading.value = false
  }
}

/** 点"查询"：条件变了必须回到第 1 页 */
function search() {
  query.pageNum = 1
  load()
}

function reset() {
  query.keyword = ''
  query.subject = ''
  query.chapter = ''
  query.knowledgePoint = ''
  query.difficulty = undefined
  query.masteryStatus = undefined
  timeRange.value = null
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

function goDetail(id: number) {
  router.push(`/wrong-questions/${id}`)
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

      <el-form-item label="科目">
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
          v-model="query.chapter"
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
          v-model="query.knowledgePoint"
          placeholder="全部"
          clearable
          :disabled="!query.chapter"
          style="width: 160px"
        >
          <el-option
            v-for="item in pointOptions"
            :key="item.id"
            :label="item.name"
            :value="item.name"
          />
        </el-select>
      </el-form-item>

      <el-form-item label="难度">
        <el-select v-model="query.difficulty" placeholder="全部" clearable style="width: 100px">
          <el-option v-for="n in 5" :key="n" :label="`${n} 星`" :value="n" />
        </el-select>
      </el-form-item>

      <el-form-item label="掌握状态">
        <el-select
          v-model="query.masteryStatus"
          placeholder="全部"
          clearable
          style="width: 130px"
        >
          <el-option label="未掌握" value="UNMASTERED" />
          <el-option label="模糊" value="VAGUE" />
          <el-option label="已掌握" value="MASTERED" />
        </el-select>
      </el-form-item>

      <el-form-item label="录入时间">
        <el-date-picker
          v-model="timeRange"
          type="datetimerange"
          range-separator="至"
          start-placeholder="开始时间"
          end-placeholder="结束时间"
          value-format="YYYY-MM-DD HH:mm:ss"
          style="width: 340px"
        />
      </el-form-item>

      <el-form-item>
        <el-button type="primary" @click="search">查询</el-button>
        <el-button @click="reset">重置</el-button>
      </el-form-item>
    </el-form>

    <!-- 表格 -->
    <el-table v-loading="loading" :data="rows" stripe style="width: 100%">
      <el-table-column prop="content" label="题目" min-width="320" show-overflow-tooltip />
      <el-table-column prop="subject" label="学科" width="90" />
      <el-table-column prop="questionType" label="题型" width="100" />
      <el-table-column label="掌握" width="100">
        <template #default="{ row }">
          <el-tag :type="masteryType(row.masteryStatus)" size="small" effect="light">
            {{ masteryText(row.masteryStatus) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="下次复习" width="170">
        <template #default="{ row }">{{ formatTime(row.nextReviewTime) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="100" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="goDetail(row.id)">详情</el-button>
        </template>
      </el-table-column>

      <template #empty>
        <el-empty description="还没有错题，去录一道吧" />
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
  </div>
</template>

<style scoped>
.filter { margin-bottom: 4px; }
.pager { display: flex; justify-content: flex-end; margin-top: 16px; }
</style>