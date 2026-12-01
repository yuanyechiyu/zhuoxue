<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { generateByKnowledgeNode, saveGeneratedQuestion } from '@/api/generate'
import type { GeneratedQuestionVO, KnowledgeNodeVO } from '@/types/api'

/** 题型选项：与录入错题页保持一致 */
const QUESTION_TYPES = ['选择题', '填空题', '判断题', '计算题', '解答题', '证明题', '应用题']

const props = defineProps<{
  modelValue: boolean
  knowledgeNode: KnowledgeNodeVO | null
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

/** 用户自选的出题参数 */
const form = reactive({
  questionType: '解答题',
  difficulty: 3
})

const loading = ref(false)
const saving = ref(false)
const saved = ref(false)
const result = ref<GeneratedQuestionVO | null>(null)
const errorMsg = ref('')
const showAnswer = ref(false)

/** 每次打开重置为默认参数，避免带上上次的选择 */
watch(
  () => props.modelValue,
  (open) => {
    if (!open) return
    form.questionType = '解答题'
    form.difficulty = 3
    result.value = null
    errorMsg.value = ''
    saved.value = false
    showAnswer.value = false
  }
)

async function generate() {
  if (!props.knowledgeNode) return

  loading.value = true
  errorMsg.value = ''
  result.value = null
  showAnswer.value = false
  saved.value = false

  try {
    // 生成接口只返回题目不入库，用户点「保存」时才真正写入数据库
    result.value = await generateByKnowledgeNode(props.knowledgeNode.id, {
      questionType: form.questionType,
      difficulty: form.difficulty
    })
  } catch (e) {
    errorMsg.value = e instanceof Error ? e.message : '生成失败，请稍后重试'
  } finally {
    loading.value = false
  }
}

async function save() {
  if (!props.knowledgeNode || !result.value) return

  saving.value = true
  try {
    await saveGeneratedQuestion({
      knowledgeNodeId: props.knowledgeNode.id,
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

/** 学段未设置时后端会返回 400，这里把用户送去个人中心补 */
const needStage = computed(() => errorMsg.value.includes('学段'))

function goProfile() {
  visible.value = false
  router.push('/profile')
}
</script>

<template>
  <el-dialog
    v-model="visible"
    :title="knowledgeNode ? `随机出题：${knowledgeNode.name}` : '随机出题'"
    width="720px"
    top="8vh"
    :close-on-click-modal="false"
  >
    <el-form :inline="true" class="config" :disabled="loading">
      <el-form-item label="知识点">
        <el-tag type="success" effect="plain">{{ knowledgeNode?.name ?? '—' }}</el-tag>
      </el-form-item>
      <el-form-item label="题型">
        <el-select v-model="form.questionType" style="width: 100px">
          <el-option v-for="t in QUESTION_TYPES" :key="t" :label="t" :value="t" />
        </el-select>
      </el-form-item>
      <el-form-item label="难度">
        <el-input-number v-model="form.difficulty" :min="1" :max="5" style="width: 100px" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :loading="loading" @click="generate">生成题目</el-button>
      </el-form-item>
    </el-form>

    <!-- 加载中：AI 真会跑几十秒，必须让用户知道"在动" -->
    <div v-if="loading" class="loading-box">
      <el-icon class="spin"><Loading /></el-icon>
      <p class="loading-title">AI 正在围绕该知识点出题…</p>
      <p class="loading-sub">通常需要 10~40 秒，请不要关闭窗口</p>
      <el-skeleton :rows="4" animated style="margin-top: 20px" />
    </div>

    <!-- 失败 -->
    <el-alert v-else-if="errorMsg" :title="errorMsg" type="error" :closable="false" show-icon>
      <template #default>
        <p v-if="needStage" class="err-tip">
          生成题目需要先选择学段。
          <el-button link type="primary" @click="goProfile">去个人中心设置</el-button>
        </p>
        <p v-else class="err-tip">可能是 AI 服务（8000 端口）未启动，或本次生成超时。</p>
      </template>
    </el-alert>

    <!-- 成功：先出题，用户确认后再保存 -->
    <template v-else-if="result">
      <div class="meta">
        <el-tag v-if="result.subject" size="small">{{ result.subject }}</el-tag>
        <el-tag v-if="result.knowledgeNodeName" size="small" type="success" effect="plain">
          {{ result.knowledgeNodeName }}
        </el-tag>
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

    <el-empty v-else description="选择题型和难度后，点击「生成题目」" />

    <template #footer>
      <el-button @click="visible = false">关闭</el-button>
      <el-button v-if="result" type="primary" :loading="saving" :disabled="saved" @click="save">
        {{ saved ? '已保存' : '保存' }}
      </el-button>
      <el-button v-if="result" :disabled="loading" @click="generate">再来一题</el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.config { margin-bottom: 4px; }
.loading-box { text-align: center; padding: 20px 0; }
.spin { font-size: 28px; color: #409eff; animation: spin 1s linear infinite; }
@keyframes spin {
  to { transform: rotate(360deg); }
}
.loading-title { margin: 12px 0 4px; font-size: 14px; color: #303133; }
.loading-sub { margin: 0; font-size: 12.5px; color: #909399; }
.err-tip { margin: 6px 0 0; font-size: 12.5px; }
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
.answer-head { display: flex; align-items: center; justify-content: space-between; margin: 16px 0 8px; }
.hidden-answer {
  border: 1px dashed #dcdfe6;
  border-radius: 8px;
  padding: 22px;
  text-align: center;
  color: #c0c4cc;
  font-size: 13px;
}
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
</style>