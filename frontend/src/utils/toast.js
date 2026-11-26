/**
 * 轻量 Toast（文档 12.2：全局统一错误提示，业务代码不重复弹窗）。
 * 不引 UI 库——三行 CSS + reactive 列表即可，保持工程轻量。
 */
import { reactive } from 'vue'

export const toastState = reactive({ list: [] })
let seq = 0

function push(message, type, duration) {
  const id = ++seq
  toastState.list.push({ id, message, type })
  setTimeout(() => {
    const i = toastState.list.findIndex((t) => t.id === id)
    if (i > -1) toastState.list.splice(i, 1)
  }, duration)
}

export function toast(message, type = 'error', duration = 2800) {
  push(String(message), type, duration)
}
toast.error = (m, d) => push(m, 'error', d ?? 3200)
toast.success = (m, d) => push(m, 'success', d ?? 2200)
toast.info = (m, d) => push(m, 'info', d ?? 2400)
