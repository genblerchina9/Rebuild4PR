<script>
import { useUserStore } from './stores/user'
import { miniWS } from './utils/websocket'
import 'uview-plus/index.scss'

export default {
  onLaunch() {
    console.log('App Launch')
    var userStore = useUserStore()
    if (userStore.isLoggedIn) {
      userStore.refreshUserInfo().catch(function() {})
      // 已登录时启动时建立 WebSocket 连接
      miniWS.connect()
    }
  },
  onShow() {
    // App 切回前台时恢复连接
    var userStore = useUserStore()
    if (userStore.isLoggedIn && !miniWS.isConnected) {
      miniWS.connect()
    }
  },
  onHide() {
    // App 进入后台时断开（节省资源）
    miniWS.disconnect()
  }
}
</script>

<style lang="scss">
page {
  background-color: $bg-page;
  font-family: -apple-system, BlinkMacSystemFont, 'PingFang SC', 'Noto Sans SC', sans-serif;
  color: $text-primary;
  font-size: $font-md;
  line-height: 1.6;
}

/* ========== 公共加载状态 ========== */
.page-loading {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 200rpx 0;
}

.loading-spinner {
  width: 48rpx;
  height: 48rpx;
  border: 4rpx solid $border-color;
  border-top-color: $brand-primary;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.loading-text {
  font-size: $font-sm;
  color: $text-secondary;
  margin-top: 16rpx;
}

/* 列表底部加载更多 */
.loading-more {
  text-align: center;
  padding: 24rpx;
  font-size: $font-sm;
  color: $text-muted;
}

/* ========== 公共空状态 ========== */
.page-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 120rpx 32rpx;
}

.empty-icon {
  font-size: 80rpx;
  margin-bottom: 16rpx;
}

.empty-text {
  font-size: $font-md;
  color: $text-muted;
}

.empty-desc {
  font-size: $font-sm;
  color: $text-muted;
  margin-top: 8rpx;
}
</style>
