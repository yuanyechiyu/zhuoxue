<script setup lang="ts">
import { onUnmounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { register, sendSmsCode } from '@/api/auth'
import { STAGES, type RegisterForm } from '@/types/api'

const router = useRouter()

const formRef = ref<FormInstance>()
const loading = ref(false)
const form = reactive<RegisterForm>({
  phone: '',
  password: '',
  code: '',
  stage: ''
})

const rules: FormRules = {
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1\d{10}$/, message: '手机号格式不正确', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度 6-20 位', trigger: 'blur' }
  ],
  code: [{ required: true, message: '请输入验证码', trigger: 'blur' }],
  stage: [{ required: true, message: '请选择学段', trigger: 'change' }]
}

/* ---------- 验证码倒计时 ---------- */
const seconds = ref(0)
let timer: number | undefined

function startCountdown() {
  seconds.value = 60
  timer = window.setInterval(() => {
    seconds.value--
    if (seconds.value <= 0) {
      window.clearInterval(timer)
      timer = undefined
    }
  }, 1000)
}

// 组件销毁时一定要清掉，否则定时器泄漏
onUnmounted(() => {
  if (timer) window.clearInterval(timer)
})

async function sendCode() {
  if (!formRef.value) return
  // 只校验手机号这一项，通过了才发请求
  const ok = await formRef.value.validateField('phone').catch(() => false)
  if (!ok) return

  await sendSmsCode(form.phone)
  ElMessage.success('验证码已发送')
  startCountdown()
}

async function submit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    await register(form)          // data 是 null，没有返回值可拿
    ElMessage.success('注册成功，请登录')
    router.replace('/login')
  } catch {
    // 拦截器已提示
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="auth-page">
    <div class="auth-card">
      <h1 class="auth-title">注册账号</h1>
      <p class="auth-sub">注册后即可开始收集错题</p>

      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="form.phone" maxlength="11" placeholder="请输入手机号" />
        </el-form-item>

        <el-form-item label="验证码" prop="code">
          <div class="code-row">
            <el-input v-model="form.code" maxlength="6" placeholder="6 位验证码" />
            <el-button :disabled="seconds > 0" @click="sendCode">
              {{ seconds > 0 ? `${seconds}s 后重发` : '发送验证码' }}
            </el-button>
          </div>
        </el-form-item>

        <el-form-item label="密码" prop="password">
          <el-input v-model="form.password" type="password" show-password placeholder="6-20 位" />
        </el-form-item>

        <el-form-item label="学段" prop="stage">
          <el-select v-model="form.stage" placeholder="请选择当前学段" style="width: 100%">
            <el-option v-for="s in STAGES" :key="s" :label="s" :value="s" />
          </el-select>
        </el-form-item>

        <el-button type="primary" class="auth-btn" :loading="loading" @click="submit">
          注册
        </el-button>
      </el-form>

      <div class="auth-foot">
        已有账号？<router-link to="/login">去登录</router-link>
      </div>
    </div>
  </div>
</template>

<style scoped>
.auth-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #eef6ff, #f7fbff);
}
.auth-card {
  width: 380px;
  padding: 32px 30px 24px;
  background: #fff;
  border-radius: 12px;
  box-shadow: 0 8px 30px rgba(64, 158, 255, 0.12);
}
.auth-title { margin: 0; font-size: 22px; text-align: center; }
.auth-sub { margin: 6px 0 18px; text-align: center; color: #909399; font-size: 13px; }
.code-row { display: flex; gap: 8px; width: 100%; }
.auth-btn { width: 100%; margin-top: 6px; }
.auth-foot { margin-top: 16px; text-align: center; font-size: 13px; color: #909399; }
</style>