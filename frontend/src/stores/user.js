import { defineStore } from 'pinia'
import { login as loginApi, register as registerApi, getMe } from '@/api'

/**
 * 用户状态：token + 用户信息，持久化在 localStorage
 */
export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem('gx_token') || '',
    user: JSON.parse(localStorage.getItem('gx_user') || 'null'),
  }),
  getters: {
    isLoggedIn: (state) => !!state.token,
    isAdmin: (state) => state.user?.role === 'ADMIN',
    nickname: (state) => state.user?.nickname || state.user?.username || '游客',
  },
  actions: {
    setAuth({ token, user }) {
      this.token = token
      this.user = user
      localStorage.setItem('gx_token', token)
      localStorage.setItem('gx_user', JSON.stringify(user))
    },
    async login(payload) {
      const data = await loginApi(payload)
      this.setAuth(data)
      return data
    },
    async register(payload) {
      const data = await registerApi(payload)
      this.setAuth(data)
      return data
    },
    async refresh() {
      if (!this.token) return
      try {
        this.user = await getMe()
        localStorage.setItem('gx_user', JSON.stringify(this.user))
      } catch (e) {
        this.logout()
      }
    },
    logout() {
      this.token = ''
      this.user = null
      localStorage.removeItem('gx_token')
      localStorage.removeItem('gx_user')
    },
  },
})
