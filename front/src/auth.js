import { reactive, computed } from 'vue'
import { authApi } from './api/services'
import { tokens } from './api/client'

const state = reactive({
  user: null,
  ready: false
})

export const auth = {
  state,
  isAuthenticated: computed(() => !!state.user),
  role: computed(() => state.user?.role || null),
  canEdit: computed(() => ['SUPPORT', 'ADMIN'].includes(state.user?.role)),
  isAdmin: computed(() => state.user?.role === 'ADMIN'),
  mustChangePassword: computed(() => !!state.user?.mustChangePassword),

  async init() {
    if (tokens.access) {
      try {
        state.user = await authApi.me()
      } catch {
        state.user = null
      }
    }
    state.ready = true
  },

  async login(username, password) {
    const data = await authApi.login(username, password)
    tokens.set(data.accessToken, data.refreshToken)
    state.user = await authApi.me()
    if (data.mustChangePassword) state.user.mustChangePassword = true
  },

  async changePassword(currentPassword, newPassword) {
    const data = await authApi.changePassword(currentPassword, newPassword)
    tokens.set(data.accessToken, data.refreshToken)
    state.user = await authApi.me()
  },

  async logout() {
    const refresh = tokens.refresh
    try {
      if (refresh) await authApi.logout(refresh)
    } catch {
      state.user = null
    }
    this.clear()
  },

  clear() {
    tokens.clear()
    state.user = null
  }
}
