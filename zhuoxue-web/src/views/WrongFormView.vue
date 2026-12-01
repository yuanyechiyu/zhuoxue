<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { createWrongQuestion } from '@/api/wrongQuestion'
import { listChapters, listKnowledgePoints, listSubjects } from '@/api/knowledgeNode'
import { useUserStore } from '@/stores/user'
import type { KnowledgeNodeVO, WrongQuestionCreateDTO } from '@/types/api'

const router = useRouter()
const user = useUserStore()

const QUESTION_TYPES = ['选择题', '填空题', '判断题', '计算题', '解答题', '证明题', '应用题', '其他']

/** 学段来自个人资料，未设置时无法限定知识点范围 */
const stage = computed(() => user.profile?.stage ?? '')

const formRef = ref<FormInstance>()
const submitting = ref(false)
const form = reactive<WrongQuestionCreateDTO>({
  content: '',
  myAnswer: '',
  questionType: '',
  correctAnswer: '',
  errorReason: ''
})

/** 三级知识点：学科 → 章节 → 知识点（叶子） */
const subjects = ref<KnowledgeNodeVO[]>([])
const chapters = ref<KnowledgeNodeVO[]>([])
const points = ref<KnowledgeNodeVO[]>([])
const selectedSubject = ref('')
const selectedChapter = ref('')
const selectedPointId = ref<number | null>(null)

async function loadSubjects() {
  if (!stage.value) return
  subjects.value = await listSubjects(stage.value)
}

async function loadChapters() {
  chapters.value = []
  points.value = []
  selectedChapter.value = ''
  selectedPointId.value = null
  form.subject = selectedSubject.value || undefined
  if (!selectedSubject.value) return
  chapters.value = await listChapters(stage.value, selectedSubject.value)
}

async function loadPoints() {
  points.value = []
  selectedPointId.value = null
  if (!selectedSubject.value || !selectedChapter.value) return
  const list = await listKnowledgePoints(stage.value, selectedSubject.value, selectedChapter.value)
  // 现有后端只允许把「本人创建」的知识点绑定到错题，系统预置节点由 AI 匹配，选了会报「知识点ID无效」
  points.value = list.filter((p) => !p.system)
}

watch(selectedSubject, loadChapters)
watch(selectedChapter, loadPoints)

onMounted(async () => {
  if (stage.value) await loadSubjects()
})

const rules: FormRules = {
  content: [
    { required: true, message: '请粘贴或输入题目内容', trigger: 'blur' },
    { min: 5, message: '题目太短了，AI 可能识别不准', trigger: 'blur' }
  ]
}

async function submit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  submitting.value = true
  try {
    const dto: WrongQuestionCreateDTO = {
      content: form.content.trim(),
      myAnswer: form.myAnswer?.trim() || undefined,
      questionType: form.questionType || undefined,
      subject: form.subject || undefined,
      knowledgeNodeId: selectedPointId.value ?? undefined,
      correctAnswer: form.correctAnswer?.trim() || undefined,
      errorReason: form.errorReason?.trim() || undefined
    }
    const created = await createWrongQuestion(dto)

    // 根据 AI 状态给出不同反馈
    if (created.aiStatus === 'SUCCESS') {
      ElMessage.success('已录入，AI 已完成分析')
    } else if (created.aiStatus === 'FAILED') {
      ElMessage.warning('题目已保存，但 AI 分析失败，可稍后手动补充错因')
    } else {
      ElMessage.info('题目已保存，AI 正在分析，稍等几秒')
    }

    // 带一个标记去详情页，让它知道要轮询
    router.replace({
      name: 'wrong-detail',
      params: { id: created.id },
      query: created.aiStatus === 'SUCCESS' ? {} : { polling: '1' }
    })
  } catch {
    // 拦截器已提示（比如超时）
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <div class="page-card">
    <h3 class="title">新增错题</h3>

    <el-alert
      v-if="!stage"
      class="stage-alert"
      type="warning"
      show-icon
      :closable="false"
      title="还没有设置学段，暂时无法选择知识点（仍可提交，由 AI 分析）"
    >
      <el-link type="primary" @click="router.push('/profile')">去个人中心补全学段</el-link>
    </el-alert>

    <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
      <el-form-item label="题目内容" prop="content">
        <el-input
          v-model="form.content"
          type="textarea"
          :rows="10"
          placeholder="例如：求极限 lim(x→0) sinx/x"
        />
      </el-form-item>

      <el-form-item label="我的答案（可选）">
        <el-input
          v-model="form.myAnswer"
          type="textarea"
          :rows="3"
          placeholder="写错时的答案，AI 会据此分析你的错误原因"
        />
      </el-form-item>

      <el-form-item label="题型（可选）">
        <el-select
          v-model="form.questionType"
          placeholder="不选则由 AI 判断"
          allow-create
          filterable
          clearable
          style="width: 220px"
        >
          <el-option v-for="t in QUESTION_TYPES" :key="t" :label="t" :value="t" />
        </el-select>
      </el-form-item>

      <el-divider content-position="left">知识点（可选，仅列出你自建的知识点）</el-divider>

      <div class="node-row">
        <div class="node-item">
          <el-form-item label="学科">
            <el-select
              v-model="selectedSubject"
              placeholder="选择学科"
              clearable
              :disabled="!stage"
              style="width: 100%"
            >
              <el-option v-for="s in subjects" :key="s.id" :label="s.name" :value="s.name" />
            </el-select>
          </el-form-item>
        </div>
        <div class="node-item">
          <el-form-item label="章节">
            <el-select
              v-model="selectedChapter"
              placeholder="选择章节"
              clearable
              :disabled="!selectedSubject"
              style="width: 100%"
            >
              <el-option v-for="c in chapters" :key="c.id" :label="c.name" :value="c.name" />
            </el-select>
          </el-form-item>
        </div>
        <div class="node-item">
          <el-form-item label="知识点">
            <el-select
              v-model="selectedPointId"
              placeholder="选择知识点"
              clearable
              :disabled="!selectedChapter"
              style="width: 100%"
            >
              <el-option v-for="p in points" :key="p.id" :label="p.name" :value="p.id" />
            </el-select>
          </el-form-item>
        </div>
      </div>

      <el-form-item label="正确答案（可选）">
        <el-input v-model="form.correctAnswer" type="textarea" :rows="2" placeholder="不填则由 AI 给出" />
      </el-form-item>

      <el-form-item label="错因（可选）">
        <el-input v-model="form.errorReason" type="textarea" :rows="2" placeholder="不填则由 AI 分析" />
      </el-form-item>

      <div class="actions">
        <el-button type="primary" :loading="submitting" @click="submit">
          {{ submitting ? 'AI 分析中，请勿关闭…' : '保存' }}
        </el-button>
        <el-button @click="router.back()">取消</el-button>
      </div>
    </el-form>
  </div>
</template>

<style scoped>
.title { margin: 0 0 6px; font-size: 16px; }
.stage-alert { margin-bottom: 16px; }
.node-row { display: flex; gap: 16px; }
.node-item { flex: 1; min-width: 0; }
.actions { display: flex; gap: 8px; }
</style>