<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { useUserStore } from '@/stores/user'
import type { LoginForm, SmsLoginForm } from '@/types/api'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const mode = ref<'password' | 'sms'>('password')
const loading = ref(false)

/* ---------- 密码登录表单 ---------- */
const pwdRef = ref<FormInstance>()
const pwdForm = reactive<LoginForm>({ phone: '', password: '' })
const pwdRules: FormRules = {
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1\d{10}$/, message: '手机号格式不正确', trigger: 'blur' }
  ],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

/* ---------- 验证码登录表单 ---------- */
const smsRef = ref<FormInstance>()
const smsForm = reactive<SmsLoginForm>({ phone: '', code: '' })
const smsRules: FormRules = {
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1\d{10}$/, message: '手机号格式不正确', trigger: 'blur' }
  ],
  code: [{ required: true, message: '请输入验证码', trigger: 'blur' }]
}

/** 进页面先清掉可能残留的过期 token */
onMounted(() => {
  if (!userStore.isLogin) userStore.clear()
})

/** 登录成功后回跳：优先 redirect，其次首页 */
function goAfterLogin() {
  const raw = route.query.redirect
  const target = typeof raw === 'string' ? raw : ''
  const safe = target.startsWith('/') && !target.startsWith('//') ? target : '/'
  router.replace(safe)
}

async function submitPassword() {
  if (!pwdRef.value) return
  const valid = await pwdRef.value.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    await userStore.loginByPassword(pwdForm)
    ElMessage.success('登录成功')
    goAfterLogin()
  } catch {
    // 失败提示已由 axios 响应拦截器统一处理
  } finally {
    loading.value = false
  }
}

async function submitSms() {
  if (!smsRef.value) return
  const valid = await smsRef.value.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    await userStore.loginBySms(smsForm)
    ElMessage.success('登录成功')
    goAfterLogin()
  } catch {
    // 同上
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="auth-page">
    <div class="auth-card">
      <h1 class="auth-title">琢学错题本</h1>
      <p class="auth-sub">把错题变成会做的题</p>

      <el-tabs v-model="mode" stretch>
        <!-- 密码登录 -->
        <el-tab-pane label="密码登录" name="password">
          <el-form
            ref="pwdRef"
            :model="pwdForm"
            :rules="pwdRules"
            label-position="top"
            @submit.prevent="submitPassword"
          >
            <el-form-item label="手机号" prop="phone">
              <el-input v-model="pwdForm.phone" placeholder="请输入手机号" maxlength="11" />
            </el-form-item>
            <el-form-item label="密码" prop="password">
              <el-input
                v-model="pwdForm.password"
                type="password"
                show-password
                placeholder="请输入密码"
                @keyup.enter="submitPassword"
              />
            </el-form-item>
            <el-button type="primary" class="auth-btn" :loading="loading" @click="submitPassword">
              登录
            </el-button>
          </el-form>
        </el-tab-pane>

        <!-- 验证码登录 -->
        <el-tab-pane label="验证码登录" name="sms">
          <el-form
            ref="smsRef"
            :model="smsForm"
            :rules="smsRules"
            label-position="top"
            @submit.prevent="submitSms"
          >
            <el-form-item label="手机号" prop="phone">
              <el-input v-model="smsForm.phone" placeholder="请输入手机号" maxlength="11" />
            </el-form-item>
            <el-form-item label="验证码" prop="code">
              <el-input v-model="smsForm.code" placeholder="请输入 6 位验证码" maxlength="6" />
            </el-form-item>
            <el-button type="primary" class="auth-btn" :loading="loading" @click="submitSms">
              登录
            </el-button>
          </el-form>
        </el-tab-pane>
      </el-tabs>

      <div class="auth-foot">
        还没有账号？
        <router-link to="/register">去注册</router-link>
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
.auth-btn { width: 100%; margin-top: 6px; }
.auth-foot { margin-top: 16px; text-align: center; font-size: 13px; color: #909399; }
</style>