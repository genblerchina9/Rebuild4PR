import { defineStore } from 'pinia'
import { getToken, setToken, removeToken, getRefreshToken, setRefreshToken, getUserInfo, setUserInfo, clearAll } from '../utils/auth'
import request from '../utils/request'

export const useUserStore = defineStore('user', {
  state: () => ({
    token: getToken() || '',
    refreshToken: getRefreshToken() || '',
    userInfo: getUserInfo() || {},
    roles: [],
    permissions: []
  }),

  getters: {
    isLoggedIn: (state) => !!state.token,
    username: (state) => state.userInfo.username || '',
    realname: (state) => state.userInfo.realname || '',
    userId: (state) => state.userInfo.userId || null
  },

  actions: {
    // 微信登录
    async wxLogin(code) {
      const res = await request.post('/public/wx/login', { code })
      const data = res.data
      if (data.needBind) {
        return { needBind: true, tempToken: data.tempToken }
      }
      this._setLoginState(data)
      return { needBind: false }
    },

    // 微信绑定
    async wxBind(bindData) {
      const res = await request.post('/public/wx/bind', bindData)
      this._setLoginState(res.data)
    },

    // 获取用户信息
    async refreshUserInfo() {
      const res = await request.get('/auth/user-info')
      const data = res.data
      this.userInfo = data
      this.roles = data.roles ? data.roles.split(',') : []
      this.permissions = data.permissions ? data.permissions.split(',') : []
      setUserInfo(data)
    },

    // 退出登录
    logout() {
      request.post('/auth/logout').catch(() => {})
      this._clearLoginState()
      uni.reLaunch({ url: '/pages/login/index' })
    },

    // 角色判断
    hasRole(role) {
      return this.roles.includes(role)
    },

    // 权限判断
    hasPermission(perm) {
      return this.permissions.includes('*:*:*') || this.permissions.includes(perm)
    },

    // 内部方法：设置登录状态
    _setLoginState(data) {
      this.token = data.accessToken
      this.refreshToken = data.refreshToken
      this.userInfo = {
        userId: data.userId,
        username: data.username,
        realname: data.realname,
        roles: data.roles,
        permissions: data.permissions
      }
      this.roles = data.roles ? data.roles.split(',') : []
      this.permissions = data.permissions ? data.permissions.split(',') : []

      setToken(data.accessToken)
      setRefreshToken(data.refreshToken)
      setUserInfo(this.userInfo)
    },

    // 内部方法：清除登录状态
    _clearLoginState() {
      this.token = ''
      this.refreshToken = ''
      this.userInfo = {}
      this.roles = []
      this.permissions = []
      clearAll()
    }
  }
})
