/** 管理端（#40、#42-#44） */
import request, { params } from './request'

export const userList = (query) => request.get('/users', { params: params(query) })

export const logList = (query) => request.get('/operation-logs', { params: params(query) })

export const systemStats = () => request.get('/statistics/system')

/** cacheKey：wordbook / word / stats / rank（白名单外后端 400） */
export const evictCache = (cacheKey) => request.delete(`/caches/${cacheKey}`)
