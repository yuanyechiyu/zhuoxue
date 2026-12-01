<script setup lang="ts">
import { computed, onMounted, onUnmounted, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listTags } from '@/api/tag'
import {
  addQuestionTag,
  deleteWrongQuestion,
  getWrongQuestion,
  listQuestionTags,
  removeQuestionTag,
  updateWrongQuestion
} from '@/api/wrongQuestion'
import type { MasteryStatus, TagVO, WrongQuestionDetailVO } from '@/types/api'
import GenerateQuestionDialog from '@/components/GenerateQuestionDialog.vue'

const props = defineProps<{ id: string }>()
const router = useRouter()

const detail = ref<WrongQuestionDetailVO | null>(null)
const loading = ref(false)
const analyzing = ref(false)

/** 「再练一题」弹窗 */
const generateVisible = ref(false)

/** 标签 */
const tags = ref<TagVO[]>([])
const allTags = ref<TagVO[]>([])
const selectedTagId = ref<number | null>(null)
const tagLoading = ref(false)

let pollTimer: number | undefined

const MASTERY_TEXT: Record<MasteryStatus, string> = {
  UNMASTERED: '未掌握',
  VAGUE: '模糊',
  MASTERED: '已掌握'
}

async function load() {
  loading.value = true
  try {
    detail.value = await getWrongQuestion(Number(props.id))
  } finally {
    loading.value = false
  }
}

/** 轮询：最多查 10 次，每次间隔 3 秒 */
function startPolling(times = 10) {
  stopPolling()
  if (times <= 0) {
    analyzing.value = false
    return
  }
  pollTimer = window.setTimeout(async () => {
    await load()
    const status = detail.value?.aiStatus
    if (status === 'PENDING' || status === 'PROCESSING') {
      startPolling(times - 1)
    } else {
      analyzing.value = false
      if (status === 'SUCCESS') ElMessage.success('AI 分析已完成')
    }
  }, 3000)
}

function stopPolling() {
  if (pollTimer) {
    window.clearTimeout(pollTimer)
    pollTimer = undefined
  }
}

function fmt(value: string | null) {
  return value ? value.replace('T', ' ').slice(0, 16) : '—'
}

/** 可选标签：排除已经打上的 */
const availableTags = computed(() =>
  allTags.value.filter((t) => !tags.value.some((x) => x.id === t.id))
)

async function loadTags() {
  tags.value = await listQuestionTags(Number(props.id))
}

async function loadAllTags() {
  allTags.value = await listTags()
}

async function onAddTag(tagId: number | null) {
  if (!tagId) return
  tagLoading.value = true
  try {
    await addQuestionTag(Number(props.id), tagId)
    ElMessage.success('已添加标签')
    selectedTagId.value = null
    await loadTags()
  } finally {
    tagLoading.value = false
  }
}

async function onRemoveTag(tag: TagVO) {
  tagLoading.value = true
  try {
    await removeQuestionTag(Number(props.id), tag.id)
    ElMessage.success('已移除标签')
    await loadTags()
  } finally {
    tagLoading.value = false
  }
}

/* 关键：监听 id，而不是只在 onMounted 里加载 */
watch(
  () => props.id,
  async () => {
    stopPolling()
    await load()
    await loadTags()

    const status = detail.value?.aiStatus
    if (status === 'PENDING' || status === 'PROCESSING') {
      analyzing.value = true
      startPolling()
    }
  },
  { immediate: true }
)

onMounted(loadAllTags)

// 用户切走时，必须把定时器还回去
onUnmounted(stopPolling)

async function onDelete() {
  const ok = await ElMessageBox.confirm('删除后无法恢复，确定删除吗？', '删除错题', {
    type: 'warning',
    confirmButtonText: '删除',
    cancelButtonText: '取消'
  }).catch(() => false)
  if (!ok) return

  await deleteWrongQuestion(Number(props.id))
  ElMessage.success('已删除')
  router.replace({ name: 'wrong-list' })
}

/** 「编辑」弹窗：后端仅支持修改题目内容、题型、我的答案、错因 */
const QUESTION_TYPES = ['选择题', '填空题', '判断题', '计算题', '解答题', '证明题', '应用题', '其他']

const editVisible = ref(false)
const editSaving = ref(false)
const editForm = reactive({
  content: '',
  questionType: '',
  myAnswer: '',
  errorReason: ''
})

function openEdit() {
  const d = detail.value
  if (!d) return
  editForm.content = d.content
  editForm.questionType = d.questionType
  editForm.myAnswer = d.myAnswer ?? ''
  editForm.errorReason = d.errorReason ?? ''
  editVisible.value = true
}

async function submitEdit() {
  if (!editForm.content.trim()) {
    ElMessage.warning('题目内容不能为空')
    return
  }
  editSaving.value = true
  try {
    // 只传后端支持的 4 个字段：传了才改，未传保持原值
    await updateWrongQuestion(Number(props.id), {
      content: editForm.content.trim(),
      questionType: editForm.questionType || undefined,
      myAnswer: editForm.myAnswer,
      errorReason: editForm.errorReason
    })
    ElMessage.success('已保存')
    editVisible.value = false
    await load()
  } finally {
    editSaving.value = false
  }
}
</script>

<template>
  <div v-loading="loading" class="page-card">
    <template v-if="detail">
      <div class="head">
        <div class="tags">
          <el-tag v-if="detail.subject" size="small">{{ detail.subject }}</el-tag>
          <el-tag v-if="detail.knowledgeNodeName" size="small" type="success" effect="plain">
            {{ detail.knowledgeNodeName }}
          </el-tag>
          <el-tag v-else size="small" type="info" effect="plain">知识点未识别</el-tag>
          <el-tag size="small" type="info">{{ detail.questionType }}</el-tag>
          <el-tag size="small" type="info">难度 {{ detail.difficulty }}/5</el-tag>
          <el-tag size="small" :type="detail.masteryStatus === 'MASTERED' ? 'success' : 'warning'">
            {{ MASTERY_TEXT[detail.masteryStatus] }}
          </el-tag>
        </div>
        <div class="actions">
          <el-button size="small" type="primary" plain @click="generateVisible = true">
            再练一题
          </el-button>
          <el-button size="small" @click="openEdit">编辑</el-button>
          <el-button size="small" type="danger" plain @click="onDelete">删除</el-button>
        </div>
      </div>

      <h3 class="q-title">题目</h3>
      <div class="q-content">{{ detail.content }}</div>

      <div class="tag-bar">
        <span class="tag-label">标签</span>
        <el-tag v-for="t in tags" :key="t.id" size="small" closable @close="onRemoveTag(t)">
          {{ t.name }}
        </el-tag>
        <el-select
          v-model="selectedTagId"
          class="tag-select"
          size="small"
          placeholder="添加标签"
          :loading="tagLoading"
          @change="onAddTag"
        >
          <el-option v-for="t in availableTags" :key="t.id" :label="t.name" :value="t.id" />
        </el-select>
        <span v-if="!availableTags.length" class="tag-empty">暂无更多标签</span>
      </div>

      <el-alert
        v-if="analyzing"
        class="mt"
        title="AI 正在分析这道题，页面会自动刷新结果"
        type="info"
        :closable="false"
        show-icon
      />
      <el-alert
        v-else-if="detail.aiStatus === 'FAILED'"
        class="mt"
        title="AI 分析失败，题目内容已保存，可手动补充错因"
        type="warning"
        :closable="false"
        show-icon
      />

      <el-descriptions class="mt" :column="2" border>
        <el-descriptions-item label="我的答案">
          {{ detail.myAnswer || '—' }}
        </el-descriptions-item>
        <el-descriptions-item label="正确答案">
          {{ detail.correctAnswer || '—' }}
        </el-descriptions-item>
        <el-descriptions-item label="错误原因">
          {{ detail.errorReason || '—' }}
        </el-descriptions-item>
        <el-descriptions-item label="下次复习">
          {{ fmt(detail.nextReviewTime) }}
        </el-descriptions-item>
        <el-descriptions-item label="复习次数">{{ detail.reviewCount }}</el-descriptions-item>
        <el-descriptions-item label="答对 / 答错">
          {{ detail.correctCount }} / {{ detail.wrongCount }}
        </el-descriptions-item>
      </el-descriptions>

      <template v-if="detail.aiSolution">
        <h3 class="q-title mt">AI 解题思路</h3>
        <div class="q-content pre">{{ detail.aiSolution }}</div>
      </template>

      <template v-if="detail.aiAnalysis">
        <h3 class="q-title mt">AI 错因分析</h3>
        <div class="q-content pre">{{ detail.aiAnalysis }}</div>
      </template>
    </template>

    <el-empty v-else-if="!loading" description="没有找到这道错题" />

    <el-dialog v-model="editVisible" title="编辑错题" width="640px" top="8vh">

      <el-form label-position="top">
        <el-form-item label="题目内容">
          <el-input v-model="editForm.content" type="textarea" :rows="8" />
        </el-form-item>
        <el-form-item label="题型">
          <el-select
            v-model="editForm.questionType"
            placeholder="选择或输入题型"
            allow-create
            filterable
            clearable
            style="width: 220px"
          >
            <el-option v-for="t in QUESTION_TYPES" :key="t" :label="t" :value="t" />
          </el-select>
        </el-form-item>
        <el-form-item label="我的答案">
          <el-input v-model="editForm.myAnswer" type="textarea" :rows="3" />
        </el-form-item>
        <el-form-item label="错因">
          <el-input v-model="editForm.errorReason" type="textarea" :rows="4" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" :loading="editSaving" @click="submitEdit">保存</el-button>
      </template>
    </el-dialog>

    <GenerateQuestionDialog
      v-model="generateVisible"
      :wrong-question-id="detail ? detail.id : null"
    />
  </div>
</template>

<style scoped>
.head { display: flex; justify-content: space-between; align-items: flex-start; gap: 12px; }
.tags { display: flex; gap: 6px; flex-wrap: wrap; }
.actions { flex: none; }
.q-title { font-size: 15px; margin: 18px 0 8px; }
.q-content {
  background: #f8fafc;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  padding: 14px 16px;
  line-height: 1.8;
  white-space: pre-wrap;
}
.mt { margin-top: 16px; }
.tag-bar { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; margin-top: 12px; }
.tag-label { font-size: 13px; color: #909399; }
.tag-select { width: 140px; }
.tag-empty { font-size: 12px; color: #c0c4cc; }
.meta { margin-bottom: 8px; }
.meta-tip { font-size: 12px; color: #909399; margin-bottom: 16px; }
</style>