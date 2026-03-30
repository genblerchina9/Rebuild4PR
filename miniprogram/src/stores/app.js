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
        // 同步更新 tabBar 消息角标
        this.updateTabBarBadge()
      } catch (e) {
        // 静默处理
      }
    },

    // 收到 WebSocket 推送时调用：立即+1 再同步服务端真实值
    onWsNotification() {
      this.unreadCount = (this.unreadCount || 0) + 1
      this.updateTabBarBadge()
      this.loadUnreadCount()
    },

    // 更新 tabBar 消息角标
    updateTabBarBadge() {
      if (this.unreadCount > 0) {
        // 显示红色角标（超过99显示99+）
        const text = this.unreadCount > 99 ? '99+' : String(this.unreadCount)
        uni.setTabBarBadge({
          index: 2, // 消息是第3个tab（从0开始）
          text: text,
          fail: () => {} // 非 TabBar 页面静默失败
        })
      } else {
        // 没有未读消息时移除角标
        uni.removeTabBarBadge({
          index: 2,
          fail: () => {} // 非 TabBar 页面静默失败
        })
      }
    },

    setStatusBarHeight(height) {
      this.statusBarHeight = height
    },

    reset() {
      this.unreadCount = 0
      this.updateTabBarBadge()
    }
  }
})
