/**
 * axios 实例（文档 12.2 请求层约定）：
 * - 统一注入 Bearer
 * - code===0 直接返回 data，204 返回 null
 * - 401 清登录态跳登录（带 redirect）；403 只提示不跳转；429 单独文案
 * - 其余错误统一 toast，调用方静默模式用 config.silent
 */
import axios from 'axios'
import { clearAuth, getToken } from '@/utils/auth'
import { toast } from '@/utils/toast'

const instance = axios.create({
  baseURL: '/api',
  timeout: 15000,
})

instance.interceptors.request.use((config) => {
  const token = getToken()
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

instance.interceptors.response.use(
  (res) => {
    if (res.status === 204 || res.data === '' || res.data === undefined) return null
    const body = res.data
    if (body && typeof body === 'object' && 'code' in body) {
      if (body.code === 0) return body.data
      // HTTP 2xx 但业务码非 0（后端约定不该出现，兜底走错误提示）
      toast.error(body.message || '操作失败')
      return Promise.reject(body)
    }
    return body
  },
  (err) => {
    const status = err.response?.status
    const body = err.response?.data
    const message = body?.message || '网络异常，请稍后重试'

    if (!err.config?.silent) {
      if (status === 401) {
        toast.info('登录已失效，请重新登录')
      } else if (status === 403) {
        toast.error('无权限访问')
      } else if (status === 429) {
        toast.error(body?.message || '请求过于频繁，请稍后再试')
      } else if (status !== 401) {
        toast.error(message)
      }
    }

    if (status === 401) {
      clearAuth()
      // 动态引入避免 request → router → views → api 的循环依赖
      import('@/router').then(({ default: router }) => {
        const current = router.currentRoute.value
        if (current.name !== 'login') {
          router.push({ name: 'login', query: { redirect: current.fullPath } })
        }
      })
    }
    return Promise.reject(Object.assign(err, { message, code: body?.code }))
  },
)

/** GET 参数序列化：跳过 null/undefined/'' */
export function params(obj) {
  const out = {}
  for (const [k, v] of Object.entries(obj || {})) {
    if (v !== null && v !== undefined && v !== '') out[k] = v
  }
  return out
}

export default instance
