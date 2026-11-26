/** 认证与用户（接口 #1-#6） */
import request from './request'

export const login = (data) => request.post('/auth/tokens', data)
export const logout = () => request.delete('/auth/tokens/current')
export const register = (data) => request.post('/users', data)

export const me = () => request.get('/users/me')
export const updateMe = (data) => request.patch('/users/me', data)
export const changePassword = (data) => request.put('/users/me/password', data)
