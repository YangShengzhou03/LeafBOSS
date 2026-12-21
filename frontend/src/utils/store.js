import { reactive } from 'vue'
import * as utils from './utils.js'
import api from '@/services/api.js'

const state = reactive({
  user: null,
  isAuthenticated: utils.isLoggedIn(),
  isAdmin: utils.getToken('admin') != null
})

const store = {
  state,

  setUser(user, role = null) {
    if (user) {
      state.user = user
      state.isAuthenticated = true
      // Only update isAdmin if role is explicitly provided
      if (role) {
        state.isAdmin = (role === 'admin')
      }
    }
  },

  clearUser(role) {
    // 只清除指定（默认为当前）角色的会话，避免一个角色登出/失效连带登出另一个
    utils.removeToken(role || this.tokenRole())
    state.user = null
    state.isAuthenticated = utils.isLoggedIn()
    // 另一角色若仍有 token，按其身份继续
    state.isAdmin = utils.getToken('admin') != null
  },

  clearAllStorage() {
    // 清除所有 localStorage
    localStorage.clear()
    // 清除所有 sessionStorage
    sessionStorage.clear()
    // 清除所有 cookies
    document.cookie.split(';').forEach(cookie => {
      const [name] = cookie.split('=')
      if (name.trim()) {
        document.cookie = `${name.trim()}=;expires=Thu, 01 Jan 1970 00:00:00 GMT;path=/`
      }
    })
  },

  tokenRole() {
    return state.isAdmin ? 'admin' : 'user'
  },

  async login(credentials, silent = false) {
    return this._doLogin(credentials, silent, 'admin')
  },

  async userLogin(credentials, silent = false) {
    return this._doLogin(credentials, silent, 'user')
  },

  async _doLogin(credentials, silent, role) {
    try {
      const loginApi = role === 'admin' ? api.admin.login : api.user.login
      const response = await loginApi(credentials, silent)

      if (response && response.code === 200 && response.data) {
        const { token, user } = response.data

        if (user && user.status === 'inactive') {
          // 禁用账号不建立会话，避免留下无效 token
          this.clearUser(role)
          return { success: false, message: '账号已被禁用，请联系管理员' }
        }

        if (token) {
          // 单活跃角色：登录成功后清除另一角色的残留 token，
          // 否则刷新页面时 state.isAdmin 会因旧 token 误判身份
          utils.removeToken(role === 'user' ? 'admin' : 'user')
          utils.saveToken(token, role)
        }

        if (user) {
          this.setUser(user, role)
        } else if (token) {
          await this.fetchCurrentUser(role)
        }

        return { success: true, message: response.message || '登录成功', user }
      }

      return { success: false, message: response?.message || '登录失败' }
    } catch (error) {
      return { success: false, message: error.message || '登录失败，请检查网络连接' }
    }
  },

  async fetchCurrentUser(role = 'admin') {
    if (!utils.isLoggedIn(role)) {
      this.clearUser(role)
      return
    }

    const fetchApi = role === 'admin' ? api.user.getCurrentUser : api.user.userGetCurrentUser
    const response = await fetchApi()

    if (response && response.code === 200 && response.data) {
      if (response.data.status === 'inactive') {
        this.clearUser(role)
        return
      }
      this.setUser(response.data, role)
    }
  },

  async adminRegister(userData) {
    try {
      const response = await api.admin.register(userData)
      if (response && response.code === 200) {
        return { success: true, message: response.message || '注册成功，请等待管理员审核' }
      }
      return { success: false, message: response?.message || '注册失败' }
    } catch (error) {
      return { success: false, message: error.message || '注册失败，请检查网络连接' }
    }
  },

  async checkAuthStatus() {
    const role = this.tokenRole()
    const token = utils.getToken(role)
    if (!token) {
      this.clearUser(role)
      return false
    }

    try {
      const decoded = utils.parseJWT(token)

      if (!decoded || !decoded.exp || decoded.exp * 1000 < Date.now()) {
        this.clearUser(role)
        return false
      }

      if (!state.user) {
        await this.fetchCurrentUser(role)
      }

      return true
    } catch (error) {
      this.clearUser(role)
      return false
    }
  },

  async logout() {
    try {
      await (this.tokenRole() === 'admin' ? api.admin.logout() : api.user.logout())
    } catch (error) {
      // ignore
    } finally {
      this.clearUser()
      this.clearAllStorage()
    }
  },

  async init() {
    const role = utils.isLoggedIn('admin') ? 'admin' : 'user'
    if (utils.isLoggedIn(role)) {
      try {
        await this.fetchCurrentUser(role)
        return true
      } catch (error) {
        this.clearUser(role)
        return false
      }
    } else {
      this.clearUser(role)
      return false
    }
  }
}

export default store
