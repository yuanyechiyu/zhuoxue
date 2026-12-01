<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { generateByWrongQuestion, saveGeneratedQuestion } from '@/api/generate'
import type { GeneratedQuestionVO } from '@/types/api'

const props = defineProps<{
  modelValue: boolean
  wrongQuestionId: number | null
}>()

const emit = defineEmits<{
  'update:modelValue': [value: boolean]
}>()

const router = useRouter()

/** el-dialog 的 v-model 需要读写两个方向，用 computed 桥接 props/emit */
const visible = computed({
  get: () => props.modelValue,
  set: (v: boolean) => emit('update:modelValue', v)
})

const loading = ref(false)
/** 保存中 */
const saving = ref(false)
/** 当前预览是否已保存入库 */
const saved = ref(false)
const result = ref<GeneratedQuestionVO | null>(null)
const errorMsg = ref('')
/** 先自己想，再看答案 */
const showAnswer = ref(false)

async function generate() {
  if (!props.wrongQuestionId) return

  loading.value = true
  errorMsg.value = ''
  result.value = null
  showAnswer.value = false
  saved.value = false

  try {
    // 生成接口只返回题目不入库，用户点「保存」时才真正写入数据库
    result.value = await generateByWrongQuestion(props.wrongQuestionId)
  } catch (e) {
    // 拦截器已经弹过一次，这里保留一份常驻提示，方便用户对照着改
    errorMsg.value = e instanceof Error ? e.message : '生成失败，请稍后重试'
  } finally {
    loading.value = false
  }
}

async function save() {
  if (!props.wrongQuestionId || !result.value) return

  saving.value = true
  try {
    await saveGeneratedQuestion({
      sourceQuestionId: props.wrongQuestionId,
      questionType: result.value.questionType,
      difficulty: result.value.difficulty,
      content: result.value.content,
      answer: result.value.answer,
      analysis: result.value.analysis,
      verified: result.value.verified,
      verifyNote: result.value.verifyNote
    })
    saved.value = true
    ElMessage.success('已保存到「AI 生成题」')
  } catch {
    // 拦截器已提示错误，保持未保存状态让用户重试
  } finally {
    saving.value = false
  }
}

/** 打开弹窗就生成；关闭时不动，避免浪费一次 AI 调用 */
watch(
  () => props.modelValue,
  (open) => {
    if (open) generate()
  }
)

/** 学段未设置时后端会返回 400，这里把用户送去个人中心补 */
const needStage = computed(() => errorMsg.value.includes('学段'))

function goProfile() {
  visible.value = false
  router.push('/profile')
}

/** 跳转到「AI 生成题」列表，方便回看与管理生成结果 */
function goGeneratedList() {
  visible.value = false
  router.push('/generated-questions')
}
</script>

<template>
  <el-dialog
    v-model="visible"
    title="再练一题"
    width="720px"
    top="8vh"
    :close-on-click-modal="false"
  >
    <!-- 加载中：AI 真会跑几十秒，必须让用户知道"在动" -->
    <div v-if="loading" class="loading-box">
      <el-icon class="spin"><Loading /></el-icon>
      <p class="loading-title">AI 正在按这道题的知识点出题…</p>
      <p class="loading-sub">通常需要 10~40 秒，请不要关闭窗口</p>
      <el-skeleton :rows="4" animated style="margin-top: 20px" />
    </div>

    <!-- 失败 -->
    <el-alert
      v-else-if="errorMsg"
      :title="errorMsg"
      type="error"
      :closable="false"
      show-icon
    >
      <template #default>
        <p v-if="needStage" class="err-tip">
          生成题目需要先选择学段。
          <el-button link type="primary" @click="goProfile">去个人中心设置</el-button>
        </p>
        <p v-else class="err-tip">可能是 AI 服务（8000 端口）未启动，或本次生成超时。</p>
      </template>
    </el-alert>

    <!-- 成功 -->
    <template v-else-if="result">
      <div class="meta">
        <el-tag v-if="result.subject" size="small">{{ result.subject }}</el-tag>
        <el-tag size="small" type="info">{{ result.questionType }}</el-tag>
        <el-tag size="small" type="info">难度 {{ result.difficulty }}/5</el-tag>
        <el-tag v-if="result.verified === 1" size="small" type="success">AI 自检通过</el-tag>
        <el-tag v-else size="small" type="warning">AI 自检未通过</el-tag>
      </div>

      <p v-if="result.verified !== 1 && result.verifyNote" class="verify-note">
        {{ result.verifyNote }}
      </p>

      <h4 class="label">题目</h4>
      <div class="content">{{ result.content }}</div>

      <div class="answer-head">
        <h4 class="label" style="margin: 0">答案与解析</h4>
        <el-button v-if="!showAnswer" link type="primary" @click="showAnswer = true">
          先自己做，再看答案
        </el-button>
        <el-button v-else link type="primary" @click="showAnswer = false">收起答案</el-button>
      </div>

      <template v-if="showAnswer">
        <h4 class="label">答案</h4>
        <div class="content answer">{{ result.answer || '—' }}</div>
        <h4 class="label">解析</h4>
        <div class="content analysis">{{ result.analysis || '—' }}</div>
      </template>
      <div v-else class="hidden-answer">答案已折叠</div>
    </template>

    <template #footer>
      <el-button v-if="result" @click="goGeneratedList">查看全部生成题</el-button>
      <el-button @click="visible = false">关闭</el-button>
      <el-button
        v-if="result"
        type="success"
        :disabled="saved"
        :loading="saving"
        @click="save"
      >
        {{ saved ? '已保存' : '保存' }}
      </el-button>
      <el-button type="primary" :loading="loading" @click="generate">
        {{ result || errorMsg ? '再来一题' : '开始生成' }}
      </el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.loading-box { padding: 10px 4px 4px; text-align: center; }
.spin { font-size: 26px; color: #409eff; animation: rotate 1.4s linear infinite; }
@keyframes rotate { to { transform: rotate(360deg); } }
.loading-title { margin: 10px 0 2px; font-weight: 600; color: #303133; }
.loading-sub { margin: 0; font-size: 12.5px; color: #909399; }
.err-tip { margin: 8px 0 0; font-size: 13px; }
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
