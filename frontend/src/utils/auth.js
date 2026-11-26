/**
 * 令牌与用户信息的本地持久化（文档 12.3：localStorage，含过期时间）。
 * request.js 与 user store 都从这里读写，避免循环依赖。
 */
const TOKEN_KEY = 'wm_token'
const EXPIRE_KEY = 'wm_token_expire'
const USER_KEY = 'wm_user'

export function getToken() {
  const token = localStorage.getItem(TOKEN_KEY)
  const expireAt = Number(localStorage.getItem(EXPIRE_KEY) || 0)
  if (!token) return null
  if (expireAt && Date.now() > expireAt) {
    clearAuth()
    return null
  }
  return token
}

export function setAuth(token, expiresIn, userInfo) {
  localStorage.setItem(TOKEN_KEY, token)
  // 提前 60s 视为过期，避免临界点发出必失败的请求
  localStorage.setItem(EXPIRE_KEY, String(Date.now() + (expiresIn - 60) * 1000))
  if (userInfo) localStorage.setItem(USER_KEY, JSON.stringify(userInfo))
}

export function setUser(userInfo) {
  localStorage.setItem(USER_KEY, JSON.stringify(userInfo))
}

export function getUser() {
  try {
    return JSON.parse(localStorage.getItem(USER_KEY) || 'null')
  } catch {
    return null
  }
}

export function clearAuth() {
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(EXPIRE_KEY)
  localStorage.removeItem(USER_KEY)
}
