<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import {
  createKnowledgeNode,
  deleteKnowledgeNode,
  listChapters,
  listKnowledgePoints,
  listSubjects,
  updateKnowledgeNode
} from '@/api/knowledgeNode'
import { useUserStore } from '@/stores/user'
import RandomGenerateDialog from '@/components/RandomGenerateDialog.vue'
import type { KnowledgeNodeVO } from '@/types/api'

const router = useRouter()
const user = useUserStore()
const stage = computed(() => user.profile?.stage ?? '')

const subjects = ref<KnowledgeNodeVO[]>([])
const chapters = ref<KnowledgeNodeVO[]>([])
const points = ref<KnowledgeNodeVO[]>([])
const currentSubject = ref<KnowledgeNodeVO | null>(null)
const currentChapter = ref<KnowledgeNodeVO | null>(null)

/** 随机出题弹窗 */
const generateVisible = ref(false)
const generatePoint = ref<KnowledgeNodeVO | null>(null)

function openGenerate(row: KnowledgeNodeVO) {
  if (!stage.value) {
    ElMessage.warning('请先设置学段')
    return
  }
  generatePoint.value = row
  generateVisible.value = true
}

async function loadPoints() {
  if (!currentSubject.value || !currentChapter.value) {
    points.value = []
    return
  }
  points.value = await listKnowledgePoints(
    stage.value,
    currentSubject.value.name,
    currentChapter.value.name
  )
}

async function loadChapters() {
  if (!currentSubject.value) {
    chapters.value = []
    points.value = []
    return
  }
  chapters.value = await listChapters(stage.value, currentSubject.value.name)
  const keep = currentChapter.value
  currentChapter.value = keep ? chapters.value.find((c) => c.id === keep.id) ?? null : null
  if (!currentChapter.value) {
    points.value = []
    return
  }
  await loadPoints()
}

async function loadSubjects() {
  if (!stage.value) return
  subjects.value = await listSubjects(stage.value)
  const keep = currentSubject.value
  currentSubject.value = keep ? subjects.value.find((s) => s.id === keep.id) ?? null : null
  if (!currentSubject.value) {
    chapters.value = []
    points.value = []
    return
  }
  await loadChapters()
}

async function selectSubject(row: KnowledgeNodeVO) {
  currentSubject.value = row
  currentChapter.value = null
  await loadChapters()
}

async function selectChapter(row: KnowledgeNodeVO) {
  currentChapter.value = row
  await loadPoints()
}

const dialogVisible = ref(false)
const dialogLevel = ref(1)
const dialogParentId = ref(0)
const editingId = ref<number | null>(null)

const submitting = ref(false)

const form = reactive({ name: '' })
const formRef = ref<FormInstance>()
const rules: FormRules = {
  name: [
    { required: true, message: '请输入名称', trigger: 'blur' },
    { max: 50, message: '名称不超过 50 个字', trigger: 'blur' }
  ]
}

function openCreate(level: number) {
  if (level === 2 && !currentSubject.value) {
    ElMessage.warning('请先选择一个学科')
    return
  }
  if (level === 3 && !currentChapter.value) {
    ElMessage.warning('请先选择一个章节')
    return
  }
  editingId.value = null
  dialogLevel.value = level
  dialogParentId.value =
    level === 1 ? 0 : level === 2 ? currentSubject.value!.id : currentChapter.value!.id
  form.name = ''
  dialogVisible.value = true
  formRef.value?.clearValidate()
}

function openRename(row: KnowledgeNodeVO) {
  if (row.system) return
  editingId.value = row.id
  dialogLevel.value = row.level
  dialogParentId.value = row.parentId
  form.name = row.name
  dialogVisible.value = true
  formRef.value?.clearValidate()
}

async function submit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  const name = form.name.trim()
  submitting.value = true
  try {
    if (editingId.value !== null) {
      await updateKnowledgeNode(editingId.value, { name })
      ElMessage.success('已重命名')
    } else {
      const subject = dialogLevel.value === 1 ? name : currentSubject.value?.name ?? ''
      await createKnowledgeNode({
        parentId: dialogParentId.value,
        stage: stage.value,
        subject,
        name,
        level: dialogLevel.value
      })
      ElMessage.success('已创建')
    }
    dialogVisible.value = false
    await loadSubjects()
  } finally {
    submitting.value = false
  }
}

/** 学科查章节、章节查知识点；知识点是否被错题引用交给后端校验 */
async function hasChildren(row: KnowledgeNodeVO) {
  if (row.level === 1) {
    const children = await listChapters(stage.value, row.name)
    return children.length > 0
  }
  if (row.level === 2) {
    const subjectName = currentSubject.value?.name ?? ''
    if (!subjectName) return false
    const children = await listKnowledgePoints(stage.value, subjectName, row.name)
    return children.length > 0
  }
  return false
}

async function remove(row: KnowledgeNodeVO) {
  if (row.system) return

  // 必须自下而上删：有子节点时直接拦截
  const blocked = await hasChildren(row).catch(() => false)
  if (blocked) {
    ElMessage.warning(
      row.level === 1 ? '该学科下还有章节，请先删除章节' : '该章节下还有知识点，请先删除知识点'
    )
    return
  }

  const typeName = row.level === 1 ? '学科' : row.level === 2 ? '章节' : '知识点'
  const ok = await ElMessageBox.confirm(
    row.level === 3
      ? `确定删除「${row.name}」吗？若已被错题引用，将无法删除。`
      : `确定删除「${row.name}」吗？`,
    `删除${typeName}`,
    { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
  ).catch(() => false)
  if (!ok) return

  await deleteKnowledgeNode(row.id)
  ElMessage.success('已删除')
  await loadSubjects()
}

onMounted(loadSubjects)
</script>

<template>
  <div>
    <el-alert
      v-if="!stage"
      class="stage-alert"
      type="warning"
      show-icon
      :closable="false"
      title="还没有设置学段，知识点按学段隔离，请先补全学段"
    >
      <el-link type="primary" @click="router.push('/profile')">去个人中心补全学段</el-link>
    </el-alert>

    <div class="panels">
      <el-card class="panel" shadow="never">
        <template #header>
          <div class="panel-head">
            <span>学科</span>
            <el-button type="primary" link @click="openCreate(1)">新建学科</el-button>
          </div>
        </template>
        <el-table
          :data="subjects"
          size="small"
          highlight-current-row
          empty-text="暂无学科"
          @row-click="selectSubject"
        >
          <el-table-column prop="name" label="名称" />
          <el-table-column width="80" align="center">
            <template #default="{ row }">
              <el-tag :type="row.system ? 'info' : 'success'" effect="plain">
                {{ row.system ? '系统' : '我的' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column width="64" align="center" label="操作">
            <template #default="{ row }">
              <el-link v-if="!row.system" type="danger" @click.stop="remove(row)">删除</el-link>
            </template>
          </el-table-column>
        </el-table>
      </el-card>

      <el-card class="panel" shadow="never">
        <template #header>
          <div class="panel-head">
            <span>章节{{ currentSubject ? `（${currentSubject.name}）` : '' }}</span>
            <el-button type="primary" link @click="openCreate(2)">新建章节</el-button>
          </div>
        </template>
        <el-table
          :data="chapters"
          size="small"
          highlight-current-row
          :empty-text="currentSubject ? '暂无章节' : '请先在左侧选择学科'"
          @row-click="selectChapter"
        >
          <el-table-column prop="name" label="名称" />
          <el-table-column width="80" align="center">
            <template #default="{ row }">
              <el-tag :type="row.system ? 'info' : 'success'" effect="plain">
                {{ row.system ? '系统' : '我的' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column width="64" align="center" label="操作">
            <template #default="{ row }">
              <el-link v-if="!row.system" type="danger" @click.stop="remove(row)">删除</el-link>
            </template>
          </el-table-column>
        </el-table>
      </el-card>

      <el-card class="panel" shadow="never">
        <template #header>
          <div class="panel-head">
            <span>知识点{{ currentChapter ? `（${currentChapter.name}）` : '' }}</span>
            <el-button type="primary" link @click="openCreate(3)">新建知识点</el-button>
          </div>
        </template>
        <el-table
          :data="points"
          size="small"
          :empty-text="currentChapter ? '暂无知识点' : '请先选择章节'"
        >
          <el-table-column prop="name" label="名称" />
          <el-table-column width="130" align="center" label="状态">
            <template #default="{ row }">
              <el-tag :type="row.system ? 'info' : 'success'" effect="plain">
                {{ row.system ? '系统' : '我的' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column width="160" align="center" label="操作">
            <template #default="{ row }">
              <el-link type="success" @click.stop="openGenerate(row)">练一练</el-link>
              <template v-if="!row.system">
                <el-link type="primary" class="del" @click.stop="openRename(row)">编辑</el-link>
                <el-link type="danger" class="del" @click.stop="remove(row)">删除</el-link>
              </template>
            </template>
          </el-table-column>
        </el-table>
      </el-card>
    </div>

    <el-dialog
      v-model="dialogVisible"
      :title="editingId !== null ? '重命名' : '新建'"
      width="420px"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="名称" prop="name">
          <el-input v-model="form.name" maxlength="50" show-word-limit placeholder="请输入名称" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">确定</el-button>
      </template>
    </el-dialog>

    <RandomGenerateDialog v-model="generateVisible" :knowledge-node="generatePoint" />
  </div>
</template>

<style scoped>
.stage-alert { margin-bottom: 16px; }
.panels { display: flex; gap: 16px; align-items: flex-start; }
.panel { flex: 1; min-width: 0; }
.panel-head { display: flex; align-items: center; justify-content: space-between; }
.del { margin-left: 10px; }
</style>
