import { defineStore } from 'pinia'
import request from '../utils/request'

export const useAppStore = defineStore('app', {
  state: () => ({
    unreadCount: 0,
    statusBarHeight: 0
  }),

  actions: {
    async loadUnreadCount() {
      try {
        const res = await request.get('/notification/unread-count')
        this.unreadCount = res.data || 0
      } catch (e) {
        // 静默处理
      }
    },

    // 收到 WebSocket 推送时调用：立即+1 再同步服务端真实值
    onWsNotification() {
      this.unreadCount = (this.unreadCount || 0) + 1
      this.loadUnreadCount()
    },

    setStatusBarHeight(height) {
      this.statusBarHeight = height
    },

    reset() {
      this.unreadCount = 0
    }
  }
})
