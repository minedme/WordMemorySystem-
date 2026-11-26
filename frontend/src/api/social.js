/** 生词本（#30-#32）、打卡（#33-#35）、统计（#36-#38）、排行榜（#39） */
import request, { params } from './request'

// 生词本
export const notebookList = (query) =>
  request.get('/users/me/notebook', { params: params(query) })
export const notebookAdd = (wordId) => request.post('/users/me/notebook/words', { wordId })
export const notebookRemove = (wordId) =>
  request.delete(`/users/me/notebook/words/${wordId}`)

// 打卡
export const checkIn = () => request.post('/check-ins', {})
export const checkInCalendar = (month) => request.get('/check-ins', { params: params({ month }) })
export const checkInSummary = () => request.get('/check-ins/summary')

// 统计
export const statsOverview = () => request.get('/statistics/overview')
export const statsTrend = (days) => request.get('/statistics/trend', { params: params({ days }) })
export const statsRetention = () => request.get('/statistics/retention')

// 排行榜
export const leaderboard = (query) => request.get('/leaderboards', { params: params(query) })
