import axios from 'axios'
import type { AxiosRequestConfig } from 'axios'
import { ElMessage } from 'element-plus'
import type { R } from '@/types/api'

const request = axios.create({
    baseURL: 'http://localhost:8080',
    timeout: 30000
})

request.interceptors.request.use(
    (config)=>{
        const token = localStorage.getItem('zx_token')

        if(token){
            config.headers.Authorization = `Bearer ${token}`
        }

        return config
    },
    (error)=>{
        return Promise.reject(error)
    }
)

request.interceptors.response.use(
    (response)=>{
        const r = response.data as R<unknown>

        if(r.code === 200) return response

        if(r.code === 401) {
            localStorage.removeItem('zx_token')
            window.location.href = '/login'
            return Promise.reject(new Error(r.message || '未登录'))
        }

        ElMessage.error(r.message || '请求失败')
        return Promise.reject(new Error(r.message || '请求失败'))
    },

    (error) => {
        let msg = '网络异常，请稍后重试'

        if (error.code === 'ECONNABORTED') {
            msg = '请求超时，AI 分析可能需要更长时间，请稍后在列表中查看结果'
        } else if (error.response) {
            msg = `服务异常（${error.response.status}）`
        } else {
            msg = '连接不上服务器，请确认后端已启动'
        }

        ElMessage.error(msg)
        return Promise.reject(error)
    }
)

export const http = {
    get<T>(url: string, params?: object, config?: AxiosRequestConfig): Promise<T> {
        return request.get<R<T>>(url, { params, ...config }).then((res) => res.data.data)
    },

    post<T>(url: string, body?: object, config?: AxiosRequestConfig): Promise<T> {
        return request.post<R<T>>(url, body, config).then((res) => res.data.data)
    },

    put<T>(url: string, body?: object, config?: AxiosRequestConfig): Promise<T> {
        return request.put<R<T>>(url, body, config).then((res) => res.data.data)
    },

    delete<T>(url: string, config?: AxiosRequestConfig): Promise<T> {
        return request.delete<R<T>>(url, config).then((res) => res.data.data)
    }
}

export default request