<script>
import { useUserStore } from './stores/user'

export default {
  onLaunch() {
    console.log('App Launch')
    // 已登录用户启动时刷新用户信息（含身份、权限等）
    var userStore = useUserStore()
    if (userStore.isLoggedIn) {
      userStore.refreshUserInfo().catch(function() {})
    }
  },
  onShow() {
    console.log('App Show')
  },
  onHide() {
    console.log('App Hide')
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
</style>
