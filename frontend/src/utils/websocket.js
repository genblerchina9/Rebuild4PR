/**
 * WebSocket管理器
 * 用于管理菜单WebSocket连接，实现实时更新功能
 *
 * @author system
 * @version 1.0.0
 */

import { useUserStore } from '@/stores/user'
import { usePermissionStore } from '@/stores/permission'
import { ElNotification } from 'element-plus'
import router from '@/router'
import { useDashboardStore } from '@/stores/dashboard'

/**
 * 获取WebSocket基础URL
 * 开发环境通过Vite代理（ws: true），生产环境直连后端
 */
function getWsBaseUrl() {
  if (import.meta.env.VITE_WS_BASE_URL) {
    return import.meta.env.VITE_WS_BASE_URL
  }
  const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
  return `${protocol}//${window.location.host}/api`
}
const WS_BASE_URL = getWsBaseUrl()

/**
 * 菜单WebSocket管理类
 */
export class MenuWebSocket {
  constructor() {
    /** @type {WebSocket|null} */
    this.ws = null
    /** @type {number|null} 重连定时器 */
    this.reconnectTimer = null
    /** @type {number|null} 心跳定时器 */
    this.heartbeatTimer = null
    /** @type {number} 重连次数 */
    this.reconnectCount = 0
    /** @type {number} 最大重连次数 */
    this.maxReconnectCount = 10
    /** @type {number} 重连延迟（毫秒） */
    this.reconnectDelay = 5000
    /** @type {number} 心跳间隔（毫秒） */
    this.heartbeatInterval = 30000
    /** @type {boolean} 是否手动关闭 */
    this.manualClose = false
    /** @type {boolean} 是否已连接 */
    this.isConnected = false
  }

  /**
   * 建立WebSocket连接
   */
  connect() {
    // 如果已经连接，先断开
    if (this.ws && this.ws.readyState === WebSocket.OPEN) {
      console.debug('[WebSocket] 已经连接，跳过重复连接')
      return
    }

    const userStore = useUserStore()
    const token = userStore.token

    if (!token) {
      console.warn('[WebSocket] 无Token，无法建立连接')
      return
    }

    this.manualClose = false

    try {
      const wsUrl = `${WS_BASE_URL}/ws/menu?token=${token}`
      console.debug('[WebSocket] 尝试连接:', wsUrl)

      this.ws = new WebSocket(wsUrl)

      this.ws.onopen = () => {
        console.debug('[WebSocket] 连接成功')
        this.isConnected = true
        this.reconnectCount = 0 // 重置重连次数
        this.startHeartbeat()
      }

      this.ws.onmessage = (event) => {
        try {
          const data = JSON.parse(event.data)
          this.handleMessage(data)
        } catch (e) {
          console.error('[WebSocket] 消息解析失败:', e)
        }
      }

      this.ws.onerror = (error) => {
        console.error('[WebSocket] 连接错误:', error)
        this.isConnected = false
      }

      this.ws.onclose = (event) => {
        console.debug('[WebSocket] 连接关闭:', event.code, event.reason)
        this.isConnected = false
        this.stopHeartbeat()

        // 非手动关闭且未超过最大重连次数，自动重连
        if (!this.manualClose && this.reconnectCount < this.maxReconnectCount) {
          this.scheduleReconnect()
        }
      }

    } catch (error) {
      console.error('[WebSocket] 创建连接失败:', error)
      this.isConnected = false
    }
  }

  /**
   * 处理接收到的消息
   *
   * @param {Object} data - 消息数据
   */
  handleMessage(data) {
    console.debug('[WebSocket] 收到消息:', data)

    switch (data.type) {
      case 'MENU_UPDATE':
        this.handleMenuUpdate(data)
        break

      case 'NOTIFICATION':
        this.handleNotification(data)
        break

      case 'PONG':
        // 心跳响应，不需要处理
        console.debug('[WebSocket] 收到心跳响应')
        break

      default:
        console.debug('[WebSocket] 未知消息类型:', data.type)
    }
  }

  /**
   * 处理菜单更新消息
   *
   * @param {Object} data - 菜单更新数据
   */
  async handleMenuUpdate(data) {
    const { menuId, operation, timestamp } = data

    console.debug('[WebSocket] 菜单更新:', { menuId, operation, timestamp })

    // 显示通知
    ElNotification({
      title: '菜单更新',
      message: this.getOperationMessage(operation),
      type: 'info',
      duration: 3000
    })

    // 延迟1秒后重新加载路由
    setTimeout(async () => {
      try {
        const permissionStore = usePermissionStore()
        await permissionStore.reloadRoutes(router)

        ElNotification({
          title: '更新完成',
          message: '菜单已更新，请继续使用',
          type: 'success',
          duration: 2000
        })
      } catch (error) {
        console.error('[WebSocket] 重载路由失败:', error)
        ElNotification({
          title: '更新失败',
          message: '菜单更新失败，请刷新页面',
          type: 'error',
          duration: 5000
        })
      }
    }, 1000)
  }

  /**
   * 处理通知推送消息
   */
  handleNotification(data) {
    const payload = data.data || {}
    console.debug('[WebSocket] 收到通知推送:', payload)

    // 显示桌面通知
    ElNotification({
      title: payload.title || '新消息',
      message: payload.content || '',
      type: payload.priority === 'HIGH' ? 'warning' : 'info',
      duration: 5000,
      onClick: () => {
        if (payload.link) {
          router.push(payload.link)
        }
      }
    })

    // 更新dashboard store未读数
    try {
      const dashboardStore = useDashboardStore()
      dashboardStore.handleNotificationPush()
    } catch (e) {
      // store可能未初始化，忽略
    }
  }

  /**
   * 获取操作提示消息
   *
   * @param {string} operation - 操作类型
   * @returns {string} 提示消息
   */
  getOperationMessage(operation) {
    const messages = {
      'CREATE': '系统菜单已新增，正在同步...',
      'UPDATE': '系统菜单已更新，正在同步...',
      'DELETE': '系统菜单已删除，正在同步...'
    }
    return messages[operation] || '系统菜单已变更，正在同步...'
  }

  /**
   * 开始心跳检测
   */
  startHeartbeat() {
    this.stopHeartbeat() // 先停止可能存在的心跳

    this.heartbeatTimer = setInterval(() => {
      if (this.ws && this.ws.readyState === WebSocket.OPEN) {
        this.ws.send(JSON.stringify({ type: 'PING' }))
        console.debug('[WebSocket] 发送心跳')
      }
    }, this.heartbeatInterval)
  }

  /**
   * 停止心跳检测
   */
  stopHeartbeat() {
    if (this.heartbeatTimer) {
      clearInterval(this.heartbeatTimer)
      this.heartbeatTimer = null
    }
  }

  /**
   * 安排重连
   */
  scheduleReconnect() {
    if (this.reconnectTimer) {
      clearTimeout(this.reconnectTimer)
    }

    this.reconnectCount++
    const delay = this.reconnectDelay * Math.min(this.reconnectCount, 3) // 最多延迟3倍

    console.debug(`[WebSocket] ${delay}ms 后尝试重连 (第${this.reconnectCount}次)`)

    this.reconnectTimer = setTimeout(() => {
      this.connect()
    }, delay)
  }

  /**
   * 断开连接
   */
  disconnect() {
    console.debug('[WebSocket] 手动断开连接')
    this.manualClose = true
    this.isConnected = false

    this.stopHeartbeat()

    if (this.reconnectTimer) {
      clearTimeout(this.reconnectTimer)
      this.reconnectTimer = null
    }

    if (this.ws) {
      this.ws.close(1000, '用户主动断开')
      this.ws = null
    }
  }

  /**
   * 获取连接状态
   *
   * @returns {boolean} 是否已连接
   */
  getConnectionStatus() {
    return this.isConnected && this.ws && this.ws.readyState === WebSocket.OPEN
  }
}

/**
 * 全局WebSocket实例
 * 在应用中使用此单例进行WebSocket操作
 */
export const menuWebSocket = new MenuWebSocket()

export default menuWebSocket
