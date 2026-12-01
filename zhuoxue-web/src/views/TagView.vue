<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { createTag, deleteTag, listTags, updateTag } from '@/api/tag'
import type { TagForm, TagVO } from '@/types/api'

/* ---------- 列表 ---------- */
const loading = ref(false)
const rows = ref<TagVO[]>([])

async function load() {
  loading.value = true
  try {
    rows.value = await listTags()
  } finally {
    loading.value = false
  }
}

/* ---------- 新增 / 编辑（共用一个弹窗） ---------- */
const dialogVisible = ref(false)
const submitting = ref(false)
/** null 表示新增，有值表示正在编辑这条 */
const editingId = ref<number | null>(null)

const formRef = ref<FormInstance>()
const form = reactive<TagForm>({ name: '', color: '' })

const rules: FormRules = {
  name: [
    { required: true, message: '请输入标签名称', trigger: 'blur' },
    { max: 20, message: '标签名不超过 20 个字', trigger: 'blur' }
  ]
}

/** 预设色板：挑几个饱和度接近的，比让用户自己调色好看 */
const PRESET_COLORS = ['#409eff', '#67c23a', '#e6a23c', '#f56c6c', '#909399', '#9c8bd6']
const DEFAULT_COLOR = '#409eff'

function openCreate() {
  editingId.value = null
  form.name = ''
  form.color = DEFAULT_COLOR
  dialogVisible.value = true
  // 弹窗渲染完再清空校验状态，否则会残留上次的红字
  formRef.value?.clearValidate()
}

function openEdit(row: TagVO) {
  editingId.value = row.id
  form.name = row.name
  form.color = row.color ?? DEFAULT_COLOR
  dialogVisible.value = true
  formRef.value?.clearValidate()
}

async function submit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  submitting.value = true
  try {
    if (editingId.value === null) {
      await createTag({ name: form.name.trim(), color: form.color })
      ElMessage.success('标签已创建')
    } else {
      await updateTag(editingId.value, { name: form.name.trim(), color: form.color })
      ElMessage.success('标签已更新')
    }
    dialogVisible.value = false
    await load()
  } catch {
    // 重名、名称为空等错误由响应拦截器统一提示，这里不用再弹一次
  } finally {
    submitting.value = false
  }
}

/* ---------- 删除 ---------- */
async function remove(row: TagVO) {
  // 这个提示文案必须说清"副作用"：删标签会连带解绑错题上的标签
  const ok = await ElMessageBox.confirm(
    `删除「${row.name}」后，所有错题上的这个标签也会被解除，确定删除吗？`,
    '删除标签',
    { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
  ).catch(() => false)
  if (!ok) return

  try {
    await deleteTag(row.id)
    ElMessage.success('已删除')
    await load()
  } catch {
    // 拦截器已提示（例如 400 标签不存在）
  }
}

function fmt(value: string) {
  return value ? value.replace('T', ' ').slice(0, 16) : '—'
}

onMounted(load)
</script>

<template>
  <div class="page-card">
    <div class="bar">
      <div>
        <h3 class="title">标签管理</h3>
        <p class="hint">标签用来给错题做自定义分类，比如「计算粗心」「概念混淆」。</p>
      </div>
      <el-button type="primary" @click="openCreate">
        <el-icon><Plus /></el-icon>
        新建标签
      </el-button>
    </div>

    <el-table v-loading="loading" :data="rows" stripe style="width: 100%">
      <el-table-column label="标签" min-width="200">
        <template #default="{ row }">
          <span class="tag-cell">
            <i class="dot" :style="{ background: row.color || '#c0c4cc' }"></i>
            {{ row.name }}
          </span>
        </template>
      </el-table-column>

      <el-table-column label="创建时间" width="180">
        <template #default="{ row }">{{ fmt(row.createTime) }}</template>
      </el-table-column>

      <el-table-column label="操作" width="140" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>

      <template #empty>
        <el-empty description="还没有标签，先建一个吧">
          <el-button type="primary" @click="openCreate">新建标签</el-button>
        </el-empty>
      </template>
    </el-table>

    <!-- 新增 / 编辑弹窗 -->
    <el-dialog
      v-model="dialogVisible"
      :title="editingId === null ? '新建标签' : '编辑标签'"
      width="420px"
      @closed="formRef?.clearValidate()"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="标签名称" prop="name">
          <el-input
            v-model="form.name"
            maxlength="20"
            show-word-limit
            placeholder="例如：计算粗心"
            @keyup.enter="submit"
          />
        </el-form-item>

        <el-form-item label="颜色">
          <el-color-picker v-model="form.color" :predefine="PRESET_COLORS" />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">
          {{ editingId === null ? '创建' : '保存' }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.bar {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 16px;
}
.title { margin: 0 0 4px; font-size: 16px; }
.hint { margin: 0; font-size: 13px; color: #909399; }
.tag-cell { display: inline-flex; align-items: center; gap: 8px; }
.dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  flex: none;
  display: inline-block;
}
</style>
