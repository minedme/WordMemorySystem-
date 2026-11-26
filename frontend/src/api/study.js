/** 学习（接口 #18-#27、#28-#29） */
import request, { params } from './request'

// 学习计划
export const myPlan = () => request.get('/users/me/study-plan', { silent: true })
export const createPlan = (data) => request.post('/study-plans', data)
export const updatePlan = (id, data) => request.put(`/study-plans/${id}`, data)
export const finishPlan = (id) => request.delete(`/study-plans/${id}`)
export const planProgress = (id) => request.get(`/study-plans/${id}/progress`)

// 学习会话
export const createSession = (data) => request.post('/study-sessions', data)
export const getSession = (sessionId) =>
  request.get(`/study-sessions/${sessionId}`, { silent: true })
export const submitAnswer = (sessionId, data) =>
  request.post(`/study-sessions/${sessionId}/answers`, data, { silent: true })

// 复习队列
export const reviewSummary = () => request.get('/review-queue')
export const rebuildQueue = () => request.put('/review-queue')
