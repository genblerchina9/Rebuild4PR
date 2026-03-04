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

    setStatusBarHeight(height) {
      this.statusBarHeight = height
    },

    reset() {
      this.unreadCount = 0
    }
  }
})
