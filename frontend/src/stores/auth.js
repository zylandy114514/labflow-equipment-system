import { defineStore } from 'pinia'
import { authApi } from '@/api'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem('lab_token') || '',
    user: JSON.parse(localStorage.getItem('lab_user') || 'null')
  }),
  getters: {
    isLoggedIn: (state) => Boolean(state.token),
    isAdmin: (state) => ['ADMIN', 'EQUIPMENT_ADMIN'].includes(state.user?.role),
    roleLabel: (state) => ({ ADMIN: '系统管理员', EQUIPMENT_ADMIN: '设备管理员', STUDENT: '学生' }[state.user?.role] || '用户')
  },
  actions: {
    async login(credentials) {
      const data = await authApi.login(credentials)
      this.token = data.accessToken
      this.user = data.userInfo
      localStorage.setItem('lab_token', this.token)
      localStorage.setItem('lab_user', JSON.stringify(this.user))
    },
    logout() {
      this.token = ''
      this.user = null
      localStorage.removeItem('lab_token')
      localStorage.removeItem('lab_user')
    }
  }
})
