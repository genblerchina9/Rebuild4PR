/**
 * 小程序 WebSocket 客户端
 * 连接后端 /ws/menu 端点，接收实时通知推送
 *
 * 消息类型：
 *   NOTIFICATION - 业务通知（审批/账单/工单等）
 *   MENU_UPDATE  - 菜单变更广播（小程序无需处理）
 *   PONG         - 心跳响应
 */

import { getToken } from './auth'
import { useAppStore } from '../stores/app'
import { BASE_URL } from './request'

// 从 BASE_URL 推导 WebSocket 地址
// BASE_URL = 'http://host:port/api'  →  WS_HOST = 'ws://host:port'
const WS_HOST = BASE_URL
  .replace(/^https:\/\//, 'wss://')
  .replace(/^http:\/\//, 'ws://')
  .replace(/\/api\/?$/, '')
// WebSocket端点路径（受Spring context-path影响，需要包含/api前缀）
const WS_ENDPOINT = '/api/ws/menu'
const HEARTBEAT_INTERVAL = 30000   // 心跳间隔 30 秒
const MAX_RECONNECT = 10           // 最大重连次数

class MiniProgramWebSocket {
  constructor() {
    this.socketTask = null
    this.isConnected = false
    this.isConnecting = false
    this.manualClose = false
    this.reconnectCount = 0
    this.heartbeatTimer = null
    this.reconnectTimer = null
  }

  connect() {
    const token = getToken()
    if (!token) {
      console.warn('[WS] 无 Token，跳过连接')
      return
    }
    // 已连接或正在连接中则不重复连接
    if (this.isConnected || this.isConnecting) return

    this.isConnecting = true
    this.manualClose = false
    const url = WS_HOST + WS_ENDPOINT + '?token=' + encodeURIComponent(token)

    this.socketTask = uni.connectSocket({ url, complete: () => {} })

    this.socketTask.onOpen(() => {
      console.log('[WS] 连接成功')
      this.isConnected = true
      this.isConnecting = false
      this.reconnectCount = 0
      this._startHeartbeat()
    })

    this.socketTask.onMessage(({ data }) => {
      try {
        const msg = JSON.parse(data)
        this._handleMessage(msg)
      } catch (e) {
        // 忽略无效消息
      }
    })

    this.socketTask.onClose(() => {
      console.log('[WS] 连接关闭')
      this.isConnected = false
      this.isConnecting = false
      this._stopHeartbeat()
      if (!this.manualClose && this.reconnectCount < MAX_RECONNECT) {
        this._scheduleReconnect()
      }
    })

    this.socketTask.onError((err) => {
      console.error('[WS] 连接错误', err)
      this.isConnected = false
      this.isConnecting = false
    })
  }

  disconnect() {
    this.manualClose = true
    this._stopHeartbeat()
    if (this.reconnectTimer) {
      clearTimeout(this.reconnectTimer)
      this.reconnectTimer = null
    }
    // 只有在已连接状态下才调用 close
    if (this.socketTask && this.isConnected) {
      try { this.socketTask.close({ code: 1000 }) } catch (e) {}
    }
    this.socketTask = null
    this.isConnected = false
    this.isConnecting = false
    this.reconnectCount = 0
  }

  send(data) {
    if (this.isConnected && this.socketTask) {
      this.socketTask.send({ data: JSON.stringify(data) })
    }
  }

  _startHeartbeat() {
    this._stopHeartbeat()
    this.heartbeatTimer = setInterval(() => {
      if (this.isConnected) {
        this.send({ type: 'PING' })
      }
    }, HEARTBEAT_INTERVAL)
  }

  _stopHeartbeat() {
    if (this.heartbeatTimer) {
      clearInterval(this.heartbeatTimer)
      this.heartbeatTimer = null
    }
  }

  _scheduleReconnect() {
    this.reconnectCount++
    // 指数退避：5s / 10s / 15s
    const delay = Math.min(this.reconnectCount, 3) * 5000
    console.log('[WS] ' + delay / 1000 + '秒后第' + this.reconnectCount + '次重连...')
    this.reconnectTimer = setTimeout(() => {
      this.reconnectTimer = null
      this.connect()
    }, delay)
  }

  _handleMessage(msg) {
    if (!msg || !msg.type) return
    switch (msg.type) {
      case 'NOTIFICATION':
        this._handleNotification(msg.data || {})
        break
      case 'PONG':
        // 心跳响应，忽略
        break
      case 'MENU_UPDATE':
        // 小程序无需处理菜单变更
        break
      default:
        break
    }
  }

  _handleNotification(payload) {
    // 1. 更新 store 未读数
    try {
      const appStore = useAppStore()
      appStore.onWsNotification()
    } catch (e) {}

    // 2. 触发 uni 事件，消息页/首页监听后自动刷新列表
    uni.$emit('ws:notification', payload)

    // 3. 系统小提示（不强制打断用户操作）
    const title = payload.title || '您有一条新消息'
    uni.showToast({
      title: title.length > 14 ? title.slice(0, 14) + '…' : title,
      icon: 'none',
      duration: 3000
    })
  }
}

export const miniWS = new MiniProgramWebSocket()
