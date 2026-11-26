/**
 * 表单校验：规则与后端注解保持一致（文档 12.5：前端即时提示，后端为准）。
 * 返回 null 表示通过，返回字符串为错误文案。
 */

const USERNAME_RE = /^[A-Za-z0-9_]{4,20}$/
const PASSWORD_RE = /^(?=.*[A-Za-z])(?=.*\d).{6,32}$/

export function checkUsername(v) {
  if (!v || !v.trim()) return '用户名不能为空'
  if (!USERNAME_RE.test(v)) return '用户名需为 4-20 位字母、数字或下划线'
  return null
}

export function checkPassword(v) {
  if (!v) return '密码不能为空'
  if (!PASSWORD_RE.test(v)) return '密码需 6-32 位，且同时包含字母与数字'
  return null
}

export function checkNickname(v) {
  if (v && v.length > 50) return '昵称不能超过 50 个字符'
  return null
}

/** 词书名称 ≤64 非空 */
export function checkBookName(v) {
  if (!v || !v.trim()) return '词书名称不能为空'
  if (v.length > 64) return '词书名称不能超过 64 个字符'
  return null
}

export const BOOK_CATEGORIES = ['CET4', 'CET6', 'KY', 'IELTS', 'TOEFL', 'GRE']

export const CATEGORY_LABEL = {
  CET4: '四级',
  CET6: '六级',
  KY: '考研',
  IELTS: '雅思',
  TOEFL: '托福',
  GRE: 'GRE',
}

/** 每日新词 5-100，复习 10-500 */
export function checkNewLimit(v) {
  const n = Number(v)
  if (!Number.isInteger(n) || n < 5 || n > 100) return '每日新词需 5-100 的整数'
  return null
}

export function checkReviewLimit(v) {
  const n = Number(v)
  if (!Number.isInteger(n) || n < 10 || n > 500) return '每日复习需 10-500 的整数'
  return null
}

/** 测验题量 1-50 */
export function checkQuizCount(v) {
  const n = Number(v)
  if (!Number.isInteger(n) || n < 1 || n > 50) return '题量需 1-50 的整数'
  return null
}
