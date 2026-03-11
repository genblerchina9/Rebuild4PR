import { defineStore } from 'pinia'
import { getToken, setToken, removeToken, getRefreshToken, setRefreshToken, getUserInfo, setUserInfo, getActiveIdentity, setActiveIdentity, clearAll } from '../utils/auth'
import request from '../utils/request'
import { miniWS } from '../utils/websocket'

export const useUserStore = defineStore('user', {
  state: () => ({
    token: getToken() || '',
    refreshToken: getRefreshToken() || '',
    userInfo: getUserInfo() || {},
    roles: [],
    permissions: [],
    activeIdentity: getActiveIdentity() || '',
    // 商户相关状态
    merchantList: [],      // 商户列表（含合同信息）
    currentMerchant: null, // 当前选中的商户
    currentContract: null  // 当前选中的合同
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
    },
    // 商户相关 getters
    hasMerchant: (state) => state.merchantList && state.merchantList.length > 0,
    merchantCount: (state) => state.merchantList ? state.merchantList.length : 0,
    // 当前商户名称
    merchantName: (state) => state.currentMerchant ? state.currentMerchant.merchantName : (state.userInfo.merchantName || ''),
    // 当前合同编号
    contractNo: (state) => state.currentContract ? state.currentContract.contractNo : '',
    // 当前铺位信息
    shopInfo: (state) => {
      if (state.currentContract) {
        return state.currentContract.shops || ''
      }
      return ''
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
      // 建立 WebSocket 连接
      miniWS.connect()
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
      // 初始化商户列表
      this._initMerchantList(data.merchantList)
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
      miniWS.disconnect()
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

      // 初始化商户列表
      this._initMerchantList(data.merchantList)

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
      this.merchantList = []
      this.currentMerchant = null
      this.currentContract = null
      clearAll()
    },

    // 内部方法：初始化商户列表
    _initMerchantList(merchantList) {
      this.merchantList = merchantList || []
      // 根据 UI 原型设计：智能默认选择
      // - 1个商户+1个合同 → 直接选中
      // - 1个商户+多合同 → 选中第一个合同
      // - 多商户 → 选中第一个商户及其第一个合同
      if (this.merchantList.length > 0) {
        const firstMerchant = this.merchantList[0]
        this.currentMerchant = firstMerchant
        if (firstMerchant.contracts && firstMerchant.contracts.length > 0) {
          this.currentContract = firstMerchant.contracts[0]
        }
      } else {
        this.currentMerchant = null
        this.currentContract = null
      }
    },

    // 切换商户
    switchMerchant(merchant) {
      this.currentMerchant = merchant
      // 自动选中该商户的第一个合同
      if (merchant.contracts && merchant.contracts.length > 0) {
        this.currentContract = merchant.contracts[0]
      } else {
        this.currentContract = null
      }
    },

    // 切换合同
    switchContract(contract) {
      this.currentContract = contract
    }
  }
})
