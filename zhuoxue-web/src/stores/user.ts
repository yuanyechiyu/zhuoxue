import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { login as loginApi, smsLogin as smsLoginApi } from '@/api/auth'
import { getProfile } from '@/api/user'
import type { LoginForm, SmsLoginForm, UserVO } from '@/types/api'

const TOKEN_KEY = 'zx_token'

export const useUserStore = defineStore('user',()=>{
    const token = ref<string>(localStorage.getItem(TOKEN_KEY) || '')
    const profile = ref<UserVO | null>(null)

    const isLogin = computed(()=>token.value !== '')
    const nickname = computed(() => {
        // 如果有昵称，直接返回昵称
        if (profile.value?.nickname) {
            return profile.value.nickname;
        }
        // 如果没有昵称，尝试取手机号后四位
        const phone = profile.value?.phone;
        if (phone) {
            return '同学' + phone.slice(-4); // slice(-4) 取最后4位
        }
        // 连手机号都没有，就只显示“同学”
        return '同学';
    });

    function setToken(value: string) {
        token.value = value
        localStorage.setItem(TOKEN_KEY, value) // 内存 + 硬盘双写
    }

    function clear() {
        token.value = ''
        profile.value = null
        localStorage.removeItem(TOKEN_KEY)
    }

    async function loadProfile() {
        try {
            profile.value = await getProfile()
        } catch {
            profile.value = null
        }
    }

    async function loginByPassword(form: LoginForm) {
        const t = await loginApi(form)
        setToken(t)
        await loadProfile()
    }

    async function loginBySms(form: SmsLoginForm) {
        const t = await smsLoginApi(form)
        setToken(t)
        await loadProfile()
    }

    function logout() {
        clear()
    }
    return {
        token,
        profile,
        isLogin,
        nickname,
        setToken,
        clear,
        loadProfile,
        loginByPassword,
        loginBySms,
        logout
    }
})