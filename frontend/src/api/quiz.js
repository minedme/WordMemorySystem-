/**
 * 测验（接口 #26-#28）：
 * - 出题 POST /quiz-sessions
 * - 单题判分 POST /quiz-sessions/{id}/gradings（点选项即时反馈，不落库）
 * - 交卷 POST /quiz-sessions/{id}/answers（成绩以此为准）
 *
 * 答案约定：选择题传所选选项的 wordId 字符串，拼写题传拼写原文。
 */
import request from './request'

export const createQuiz = (data) => request.post('/quiz-sessions', data, { silent: true })

/** 单题判分：返回对错 + 每个选项对应的单词/释义 */
export const gradeAnswer = (sessionId, wordId, answer) =>
  request.post(`/quiz-sessions/${sessionId}/gradings`, { wordId, answer })

export const submitQuiz = (sessionId, answers) =>
  request.post(`/quiz-sessions/${sessionId}/answers`, { answers })
