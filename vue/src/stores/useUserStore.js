import { defineStore } from 'pinia'

const STORAGE_KEY = 'gy_member'

function readStorage() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY)
    if (!raw) return { token: '', user: null }
    const data = JSON.parse(raw)
    return { token: data.token || '', user: data.user || null }
  } catch (e) {
    return { token: '', user: null }
  }
}

export const useUserStore = defineStore('user', {
  state: () => {
    const { token, user } = readStorage()
    return { token, user }
  },
  getters: {
    isLogin: (state) => !!state.token,
    isAdmin: (state) => state.user?.role === 'ADMIN',
    nickname: (state) => state.user?.nickname || state.user?.username || '用户',
    avatar: (state) => state.user?.avatar || '/uploads/demo/avatar1.svg'
  },
  actions: {
    setLogin(token, user) {
      this.token = token
      this.user = user
      localStorage.setItem(STORAGE_KEY, JSON.stringify({ token, user }))
    },
    setUser(user) {
      this.user = user
      localStorage.setItem(STORAGE_KEY, JSON.stringify({ token: this.token, user }))
    },
    logout() {
      this.token = ''
      this.user = null
      localStorage.removeItem(STORAGE_KEY)
    }
  }
})
