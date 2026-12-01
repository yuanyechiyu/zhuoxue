import { http } from './request'
import type { LoginForm, RegisterForm, SmsLoginForm } from '@/types/api'

/** 发送短信验证码 —— POST /api/auth/sms/send */
export function sendSmsCode(phone: string) {
  return http.post<string>('/api/auth/sms/send', { phone })
}

/** 短信验证码登录 —— POST /api/auth/sms/login，data 是 token */
export function smsLogin(form: SmsLoginForm) {
  return http.post<string>('/api/auth/sms/login', form)
}

/** 手机号密码登录 —— POST /api/auth/login，data 是 token */
export function login(form: LoginForm) {
  return http.post<string>('/api/auth/login', form)
}

/** 注册 —— POST /api/auth/register，data 是 null */
export function register(form: RegisterForm) {
  return http.post<void>('/api/auth/register', form)
}