/** 词库（接口 #7-#17） */
import request, { params } from './request'

export const listBooks = (query) => request.get('/word-books', { params: params(query) })
export const bookDetail = (id) => request.get(`/word-books/${id}`)
export const bookWords = (id, query) =>
  request.get(`/word-books/${id}/words`, { params: params(query) })

export const createBook = (data) => request.post('/word-books', data)
export const updateBook = (id, data) => request.put(`/word-books/${id}`, data)
export const deleteBook = (id) => request.delete(`/word-books/${id}`)
export const addWords = (id, wordIds) => request.post(`/word-books/${id}/words`, { wordIds })
export const removeWord = (id, wordId) => request.delete(`/word-books/${id}/words/${wordId}`)

export const searchWords = (query) => request.get('/words', { params: params(query) })

/** 导入（#15/#16）：提交用独立超时，轮询用短超时 */
export const submitImport = (file, bookId, onProgress) => {
  const form = new FormData()
  form.append('file', file)
  const cfg = { timeout: 60000, headers: { 'Content-Type': 'multipart/form-data' } }
  if (bookId) cfg.params = { bookId }
  if (onProgress) cfg.onUploadProgress = onProgress
  return request.post('/word-import-tasks', form, cfg)
}
export const importProgress = (taskId) =>
  request.get(`/word-import-tasks/${taskId}`, { timeout: 10000 })
