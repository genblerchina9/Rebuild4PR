import { defineStore } from 'pinia'
import { getToken, setToken, removeToken, getRefreshToken, setRefreshToken, getUserInfo, setUserInfo, getActiveIdentity, setActiveIdentity, clearAll } from '../utils/auth'
import request from '../utils/request'

export const useUserStore = defineStore('user', {
  state: () => ({
    token: getToken() || '',
    refreshToken: getRefreshToken() || '',
    userInfo: getUserInfo() || {},
    roles: [],
    permissions: [],
    activeIdentity: getActiveIdentity() || ''
  }),

  getters: {
    isLoggedIn: (state) => !!state.token,
    username: (state) => state.userInfo.username || '',
    realname: (state) => state.userInfo.realname || '',
    userId: (state) => state.userInfo.userId || null,
    isMerchant: (state) => {
      // 优先用 activeIdentity（切换后），否则用 userType 或 merchantId 判断
      // activeIdentity 可能是 'merchant'（小写）或 'MERCHANT'（大写）
      if (state.activeIdentity) return state.activeIdentity === 'merchant' || state.activeIdentity === 'MERCHANT'
      if (state.userInfo.userType === 'MERCHANT') return true
      return false
    },
    merchantId: (state) => state.userInfo.merchantId || null,
    availableIdentities: (state) => state.userInfo.availableIdentities || [],
    hasDualIdentity: (state) => {
      var ids = state.userInfo.availableIdentities
      return ids && ids.length > 1
    },
    currentIdentityLabel: (state) => {
      var identity = state.activeIdentity || state.userInfo.userType || 'STAFF'
      return identity === 'merchant' || identity === 'MERCHANT' ? '商户身份' : '商管身份'
    }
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
      // 登录成功后拉取完整用户信息（含 availableIdentities、merchantId 等）
      await this.refreshUserInfo()
      return { needBind: false }
    },

    // 微信绑定
    async wxBind(bindData) {
      const res = await request.post('/public/wx/bind', bindData)
      this._setLoginState(res.data)
      await this.refreshUserInfo()
    },

    // 获取用户信息
    async refreshUserInfo() {
      const res = await request.get('/auth/user-info')
      const data = res.data
      this.userInfo = data
      this.roles = data.roles ? data.roles.split(',') : []
      this.permissions = data.permissions ? data.permissions.split(',') : []
      setUserInfo(data)
      // 初始化 activeIdentity（如果未设置）
      if (!this.activeIdentity && data.availableIdentities && data.availableIdentities.length > 0) {
        var defaultIdentity = data.userType || data.availableIdentities[0]
        this.activeIdentity = defaultIdentity
        setActiveIdentity(defaultIdentity)
      }
    },

    // 切换身份
    switchIdentity(identity) {
      this.activeIdentity = identity
      setActiveIdentity(identity)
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
        permissions: data.permissions,
        userType: data.userType,
        merchantId: data.merchantId,
        merchantName: data.merchantName,
        availableIdentities: data.availableIdentities,
        deptName: data.deptName,
        orgName: data.orgName
      }
      this.roles = data.roles ? data.roles.split(',') : []
      this.permissions = data.permissions ? data.permissions.split(',') : []

      setToken(data.accessToken)
      setRefreshToken(data.refreshToken)
      setUserInfo(this.userInfo)

      // 初始化身份（默认使用 userType）
      var identity = data.userType || 'STAFF'
      this.activeIdentity = identity
      setActiveIdentity(identity)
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
