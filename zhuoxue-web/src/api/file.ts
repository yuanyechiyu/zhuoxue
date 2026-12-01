import { http } from './request'
import type { AvatarUploadVO } from '@/types/api'

/**
 * 上传头像 —— POST /api/file/avatar
 *
 * 三个和后端强绑定的细节，任何一处不对都会失败：
 * ① 必须是 multipart/form-data 表单，不能用 JSON 传 Base64；
 * ② 表单字段名固定为 file（后端是 @RequestParam("file") MultipartFile）；
 * ③ 不要手动设置 Content-Type。浏览器需要自己往里面写 boundary，
 *    你写死 "multipart/form-data" 反而会让后端解析失败。
 *    axios 检测到参数是 FormData 时，会自动把默认的 JSON 头去掉。
 */
export function uploadAvatar(file: File) {
  const formData = new FormData()
  formData.append('file', file)

  return http.post<AvatarUploadVO>('/api/file/avatar', formData, {
    // 图片上传比普通请求慢，单独放宽到 60 秒
    timeout: 60000
  })
}

/** 后端 MinIO 允许的类型：只有这三种（MinioFileStorageServiceImpl 里写死的） */
const ALLOWED_TYPES = ['image/jpeg', 'image/png', 'image/webp']

/** 后端限制单文件 2MB（application.yaml 的 minio.max-size-mb） */
const MAX_SIZE_MB = 2

/**
 * 上传前的本地校验：返回错误提示，通过则返回 null。
 * 先在前端拦一道，能省掉一次"上传完才被拒"的往返。
 */
export function validateAvatar(file: File): string | null {
  if (!ALLOWED_TYPES.includes(file.type)) {
    return '只支持 JPG / PNG / WebP 格式的图片'
  }
  if (file.size > MAX_SIZE_MB * 1024 * 1024) {
    return `图片不能超过 ${MAX_SIZE_MB}MB（当前 ${(file.size / 1024 / 1024).toFixed(1)}MB）`
  }
  return null
}
