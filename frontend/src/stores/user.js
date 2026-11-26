/** 用户状态（文档 12.3：token / userInfo / login / logout / refreshProfile） */
import { defineStore } from 'pinia'
import * as api from '@/api/auth'
import { clearAuth, getToken, getUser, setAuth, setUser } from '@/utils/auth'

export const useUserStore = defineStore('user', {
  state: () => ({
    token: getToken(),
    userInfo: getUser(),
  }),
  getters: {
    isLogin: (s) => !!s.token,
    isAdmin: (s) => s.userInfo?.role === 'ADMIN',
    nickname: (s) => s.userInfo?.nickname || s.userInfo?.username || '同学',
  },
  actions: {
    async login(form) {
      const vo = await api.login(form) // { token, expiresIn, user }
      setAuth(vo.token, vo.expiresIn, vo.user)
      this.token = vo.token
      this.userInfo = vo.user
    },
    async logout() {
      try {
        await api.logout()
      } finally {
        this.reset()
      }
    },
    reset() {
      clearAuth()
      this.token = null
      this.userInfo = null
    },
    async refreshProfile() {
      const vo = await api.me()
      setUser(vo)
      this.userInfo = vo
      return vo
    },
  },
})
