import { defineStore } from 'pinia'
import { authApi } from '../api'
import { TOKEN_KEY, USER_KEY } from '../api/http'

function readUser() {
  try {
    return JSON.parse(localStorage.getItem(USER_KEY) || 'null')
  } catch (e) {
    return null
  }
}

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem(TOKEN_KEY) || '',
    user: readUser()
  }),
  getters: {
    isLoggedIn: (state) => !!state.token,
    isAdmin: (state) => !!(state.user && state.user.roles && state.user.roles.includes('ADMIN')),
    displayName: (state) => (state.user && (state.user.realName || state.user.username)) || '未登录',
    initials: (state) => {
      const name = (state.user && (state.user.realName || state.user.username)) || '?'
      return name.slice(0, 1).toUpperCase()
    }
  },
  actions: {
    persist() {
      if (this.token) {
        localStorage.setItem(TOKEN_KEY, this.token)
      } else {
        localStorage.removeItem(TOKEN_KEY)
      }
      if (this.user) {
        localStorage.setItem(USER_KEY, JSON.stringify(this.user))
      } else {
        localStorage.removeItem(USER_KEY)
      }
    },
    async login(form) {
      const data = await authApi.login(form)
      this.token = data.token
      this.user = data.user
      this.persist()
      return data
    },
    async fetchMe() {
      const data = await authApi.me()
      this.user = data
      this.persist()
      return data
    },
    async logout() {
      try {
        await authApi.logout()
      } catch (e) {

      }
      this.token = ''
      this.user = null
      this.persist()
    }
  }
})
