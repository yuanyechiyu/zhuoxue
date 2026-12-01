<script setup lang="ts">
import { onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { uploadAvatar, validateAvatar } from '@/api/file'
import { updateProfile } from '@/api/user'
import { useUserStore } from '@/stores/user'
import { STAGES } from '@/types/api'

const user = useUserStore()

const uploading = ref(false)
const saving = ref(false)

const formRef = ref<FormInstance>()
const form = reactive({
  nickname: '',
  stage: ''
})

const rules: FormRules = {
  nickname: [
    { required: true, message: '昵称不能为空', trigger: 'blur' },
    { max: 20, message: '昵称不超过 20 个字', trigger: 'blur' }
  ]
}

/** 资料加载完成后回填表单（刷新页面时 store 里可能还没有数据） */
watch(
  () => user.profile,
  (p) => {
    if (!p) return
    form.nickname = p.nickname ?? ''
    form.stage = p.stage ?? ''
  },
  { immediate: true }
)

onMounted(async () => {
  if (!user.profile) await user.loadProfile()
})

/* ---------- 头像上传 ---------- */

/** 上传前拦截：类型 / 大小不合规就不发请求，省一次往返 */
function beforeUpload(file: File) {
  const err = validateAvatar(file)
  if (err) {
    ElMessage.error(err)
    return false
  }
  return true
}

/**
 * 自定义上传：接管 el-upload 的默认请求。
 * 注意返回的是 Promise，el-upload 会据此显示进度/状态。
 */
async function handleUpload(options: { file: File }) {
  uploading.value = true
  try {
    // 第一步：只上传文件，拿到访问地址
    const res = await uploadAvatar(options.file)

    // 第二步：把地址写进个人资料。上传和保存是两件事，必须都做。
    await updateProfile({ avatarUrl: res.avatarUrl })

    // 第三步：刷新 store，顶栏头像立刻变化
    await user.loadProfile()

    ElMessage.success('头像已更新')
  } catch {
    // 拦截器已提示（413 太大 / 500 存储异常等）
  } finally {
    uploading.value = false
  }
}

/* ---------- 保存资料 ---------- */
async function save() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  saving.value = true
  try {
    // 只传改动的字段，符合后端"传了才改"的语义
    await updateProfile({ nickname: form.nickname.trim(), stage: form.stage })
    await user.loadProfile()
    ElMessage.success('资料已保存')
  } catch {
    // 昵称超长、学段非法等由拦截器提示
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <div class="page-card profile">
    <div class="bar">
      <div>
        <h3 class="title">个人中心</h3>
      </div>
    </div>

    <div class="avatar-row">
      <el-upload
        class="avatar-uploader"
        :show-file-list="false"
        :before-upload="beforeUpload"
        :http-request="handleUpload"
        accept="image/jpeg,image/png,image/webp"
      >
        <div v-loading="uploading" class="avatar-box">
          <el-avatar v-if="user.profile?.avatarUrl" :size="92" :src="user.profile.avatarUrl" />
          <el-icon v-else class="plus"><Plus /></el-icon>
        </div>
      </el-upload>

      <div class="avatar-tip">
        <p class="strong">点击左侧更换头像</p>
        <p>支持 JPG / PNG / WebP，大小不超过 2MB。</p>
        <p class="phone">手机号：{{ user.profile?.phone || '—' }}</p>
      </div>
    </div>

    <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="form">
      <el-form-item label="昵称" prop="nickname">
        <el-input v-model="form.nickname" maxlength="20" show-word-limit placeholder="给自己起个名字" />
      </el-form-item>

      <el-form-item label="学段" prop="stage">
        <el-select v-model="form.stage" placeholder="请选择当前学段" style="width: 100%">
          <el-option v-for="s in STAGES" :key="s" :label="s" :value="s" />
        </el-select>
      </el-form-item>

      <el-button type="primary" :loading="saving" @click="save">保存</el-button>
    </el-form>
  </div>
</template>

<style scoped>
.profile { max-width: 560px; }
.bar { margin-bottom: 20px; }
.title { margin: 0 0 4px; font-size: 16px; }
.avatar-row { display: flex; align-items: center; gap: 20px; margin-bottom: 24px; }
.avatar-uploader :deep(.el-upload) { display: block; }
.avatar-box {
  width: 92px;
  height: 92px;
  border-radius: 50%;
  border: 1px dashed #dcdfe6;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: border-color 0.2s;
  overflow: hidden;
  background: #fafcff;
}
.avatar-box:hover { border-color: #409eff; }
.plus { font-size: 22px; color: #909399; }
.avatar-tip p { margin: 0 0 4px; font-size: 13px; color: #909399; }
.avatar-tip .strong { color: #303133; font-weight: 600; font-size: 14px; }
.avatar-tip .phone { margin-top: 8px; color: #606266; }
.form { max-width: 380px; }
</style>
