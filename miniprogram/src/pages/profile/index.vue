<template>
  <view class="profile-page">
    <!-- ========== 蓝渐变头部 ========== -->
    <view class="grad-head" :style="{ paddingTop: (statusBarPx + 12) + 'px' }">
      <view class="decor-circle decor-circle--1"></view>
      <view class="decor-circle decor-circle--2"></view>

      <view class="g-title">我的</view>

      <!-- 用户信息 -->
      <view class="user-row">
        <view class="user-avatar">
          <text class="avatar-letter">{{ avatarLetter }}</text>
        </view>
        <view class="user-info">
          <text class="user-name">{{ userStore.realname || userStore.username || '未登录' }}</text>
          <view class="user-role-tag">
            <text class="role-tag-text">{{ roleText }}</text>
          </view>
        </view>
      </view>
    </view>

    <!-- ========== 身份切换卡 ========== -->
    <view v-if="userStore.hasDualIdentity" class="identity-card">
      <view class="identity-header">
        <text class="identity-title">当前身份</text>
        <text class="identity-current">{{ userStore.currentIdentityLabel }}</text>
      </view>
      <view class="identity-options">
        <view
          v-for="id in userStore.availableIdentities"
          :key="id"
          class="identity-option"
          :class="{ active: isIdentityActive(id) }"
          @tap="handleSwitchIdentity(id)"
        >
          <AppIcon :name="id === 'STAFF' ? 'account' : 'shop'" color="#3C3C43" :size="40" />
          <text class="identity-option__label">{{ id === 'STAFF' ? '商管身份' : '商户身份' }}</text>
          <view v-if="isIdentityActive(id)" class="identity-option__check">
            <AppIcon name="check" color="#FFFFFF" :size="24" />
          </view>
        </view>
      </view>
    </view>

    <!-- ========== 分组菜单卡 ========== -->
    <view class="menu-section">
      <!-- 账号与安全 -->
      <view class="menu-group">
        <text class="menu-group-title">账号与安全</text>
        <view class="menu-card">
          <view class="menu-item" @tap="handleNotifySetting">
            <AppIcon name="bell" color="#3C3C43" :size="36" bg="rgba(60,60,67,0.06)" :box="72" />
            <text class="menu-text">通知设置</text>
            <AppIcon name="arrowRight" color="#C7C7CC" :size="28" />
          </view>
          <view class="menu-divider"></view>
          <view class="menu-item" @tap="handleUnbind">
            <AppIcon name="weixin" color="#3C3C43" :size="36" bg="rgba(60,60,67,0.06)" :box="72" />
            <text class="menu-text">解绑微信</text>
            <AppIcon name="arrowRight" color="#C7C7CC" :size="28" />
          </view>
        </view>
      </view>

      <!-- 通用设置 -->
      <view class="menu-group">
        <text class="menu-group-title">通用设置</text>
        <view class="menu-card">
          <view class="menu-item">
            <AppIcon name="location" color="#3C3C43" :size="36" bg="rgba(60,60,67,0.06)" :box="72" />
            <text class="menu-text">语言设置</text>
            <text class="menu-value">简体中文</text>
            <AppIcon name="arrowRight" color="#C7C7CC" :size="28" />
          </view>
          <view class="menu-divider"></view>
          <view class="menu-item">
            <AppIcon name="reload" color="#3C3C43" :size="36" bg="rgba(60,60,67,0.06)" :box="72" />
            <text class="menu-text">清除缓存</text>
            <text class="menu-value">23.5MB</text>
            <AppIcon name="arrowRight" color="#C7C7CC" :size="28" />
          </view>
        </view>
      </view>

      <!-- 帮助与反馈 -->
      <view class="menu-group">
        <text class="menu-group-title">帮助与反馈</text>
        <view class="menu-card">
          <view class="menu-item">
            <AppIcon name="file" color="#3C3C43" :size="36" bg="rgba(60,60,67,0.06)" :box="72" />
            <text class="menu-text">使用帮助</text>
            <AppIcon name="arrowRight" color="#C7C7CC" :size="28" />
          </view>
          <view class="menu-divider"></view>
          <view class="menu-item">
            <AppIcon name="chat" color="#3C3C43" :size="36" bg="rgba(60,60,67,0.06)" :box="72" />
            <text class="menu-text">意见反馈</text>
            <AppIcon name="arrowRight" color="#C7C7CC" :size="28" />
          </view>
        </view>
      </view>

      <!-- 关于 -->
      <view class="menu-group">
        <text class="menu-group-title">关于小函云管家</text>
        <view class="menu-card">
          <view class="menu-item" @tap="handleAbout">
            <AppIcon name="info" color="#3C3C43" :size="36" bg="rgba(60,60,67,0.06)" :box="72" />
            <text class="menu-text">关于系统</text>
            <text class="menu-value">v1.0.0</text>
            <AppIcon name="arrowRight" color="#C7C7CC" :size="28" />
          </view>
        </view>
      </view>
    </view>

    <!-- ========== 退出登录 ========== -->
    <view class="logout-section">
      <view class="logout-btn" @tap="handleLogout">
        <text class="logout-btn__text">退出登录</text>
      </view>
    </view>

    <!-- ========== 底部版权 ========== -->
    <view class="footer">
      <text class="copyright">© 2026 小函云管家</text>
    </view>
  </view>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useUserStore } from '../../stores/user'
import { wxUnbind } from '../../api/auth'

const userStore = useUserStore()
const statusBarPx = ref(0)

onMounted(() => {
  const sysInfo = uni.getSystemInfoSync()
  statusBarPx.value = sysInfo.statusBarHeight || 0
})

// 头像首字母
const avatarLetter = computed(() => {
  const name = userStore.realname || userStore.username || ''
  return name.charAt(0).toUpperCase() || 'U'
})

// 角色文本
const roleText = computed(() => {
  const info = userStore.userInfo
  if (info.roles) {
    const roleStr = typeof info.roles === 'string' ? info.roles : ''
    return roleStr || '普通用户'
  }
  return '普通用户'
})

// 判断身份是否处于激活状态
function isIdentityActive(identity) {
  const current = userStore.activeIdentity || userStore.userInfo.userType
  return current === identity ||
    current?.toUpperCase() === identity?.toUpperCase()
}

// 切换身份
function handleSwitchIdentity(identity) {
  if (isIdentityActive(identity)) return
  userStore.switchIdentity(identity)
  uni.showToast({
    title: '已切换为' + (identity === 'STAFF' ? '商管身份' : '商户身份'),
    icon: 'success'
  })
  setTimeout(function() {
    uni.switchTab({ url: '/pages/home/index' })
  }, 500)
}

// 通知设置
function handleNotifySetting() {
  uni.showToast({ title: '功能开发中', icon: 'none' })
}

// 解绑微信
function handleUnbind() {
  uni.showModal({
    title: '解绑微信',
    content: '解绑后需要重新绑定才能登录，确定解绑吗？',
    success: async (res) => {
      if (res.confirm) {
        try {
          await wxUnbind()
          uni.showToast({ title: '已解绑', icon: 'success' })
          userStore.logout()
        } catch (e) {
          uni.showToast({ title: '解绑失败', icon: 'none' })
        }
      }
    }
  })
}

// 关于系统
function handleAbout() {
  uni.showModal({
    title: '关于小函云管家',
    content: '小函云管家 v1.0.0\n智慧商业移动服务平台',
    showCancel: false,
    confirmText: '知道了'
  })
}

// 退出登录
function handleLogout() {
  uni.showModal({
    title: '退出登录',
    content: '确定要退出登录吗？',
    success: (res) => {
      if (res.confirm) {
        userStore.logout()
      }
    }
  })
}
</script>

<style lang="scss" scoped>
.profile-page {
  min-height: 100vh;
  background: #F4F6FB;
  padding-bottom: env(safe-area-inset-bottom);
}

/* ========== 蓝渐变头部 ========== */
.grad-head {
  position: relative;
  background: linear-gradient(160deg, #5B8DEF 0%, #3B6FE0 55%, #2F5BC9 100%);
  padding: 16rpx 36rpx 64rpx;
  border-radius: 0 0 52rpx 52rpx;
  overflow: hidden;
}
.decor-circle {
  position: absolute;
  border-radius: 50%;
  pointer-events: none;
}
.decor-circle--1 {
  width: 320rpx; height: 320rpx;
  top: -120rpx; right: -80rpx;
  background: radial-gradient(circle, rgba(255,255,255,0.16), transparent 70%);
}
.decor-circle--2 {
  width: 220rpx; height: 220rpx;
  top: 140rpx; left: -60rpx;
  background: radial-gradient(circle, rgba(255,255,255,0.08), transparent 70%);
}

.g-title {
  font-size: 36rpx;
  font-weight: 700;
  color: #fff;
  position: relative;
  z-index: 2;
  padding: 8rpx 0 24rpx;
}

/* 用户信息 */
.user-row {
  display: flex;
  align-items: center;
  gap: 28rpx;
  position: relative;
  z-index: 2;
}
.user-avatar {
  width: 128rpx; height: 128rpx;
  border-radius: 50%;
  background: rgba(255,255,255,0.25);
  border: 4rpx solid rgba(255,255,255,0.4);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}
.avatar-letter {
  font-size: 52rpx;
  font-weight: 800;
  color: #fff;
}
.user-info {
  flex: 1;
  min-width: 0;
}
.user-name {
  display: block;
  font-size: 40rpx;
  font-weight: 800;
  color: #fff;
}
.user-role-tag {
  display: inline-flex;
  margin-top: 12rpx;
  padding: 6rpx 20rpx;
  background: rgba(255,255,255,0.22);
  border-radius: 24rpx;
}
.role-tag-text {
  font-size: 22rpx;
  color: #fff;
  font-weight: 500;
}

/* ========== 身份切换卡 ========== */
.identity-card {
  background: #fff;
  margin: 28rpx;
  padding: 32rpx;
  border-radius: 32rpx;
  box-shadow: 0 8rpx 28rpx rgba(28,34,48,0.05);
}
.identity-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 24rpx;
}
.identity-title {
  font-size: 30rpx;
  font-weight: 700;
  color: #1A1F36;
}
.identity-current {
  font-size: 24rpx;
  color: #3B6FE0;
  font-weight: 500;
}
.identity-options {
  display: flex;
  gap: 20rpx;
}
.identity-option {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 28rpx 0;
  border-radius: 20rpx;
  border: 1.5rpx solid #E5E8EE;
  background: #FAFBFC;
  position: relative;
}
.identity-option.active {
  border-color: #3B6FE0;
  background: #EBF3FF;
}
.identity-option__label {
  font-size: 26rpx;
  color: #5A6273;
  font-weight: 500;
}
.identity-option.active .identity-option__label {
  color: #3B6FE0;
  font-weight: 600;
}
.identity-option__check {
  position: absolute;
  top: 12rpx; right: 12rpx;
  width: 36rpx; height: 36rpx;
  background: #3B6FE0;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
}

/* ========== 菜单列表 ========== */
.menu-section {
  padding: 0 28rpx;
}
.menu-group {
  margin-bottom: 28rpx;
}
.menu-group-title {
  display: block;
  font-size: 26rpx;
  font-weight: 600;
  color: #9AA3B2;
  margin-bottom: 16rpx;
  padding-left: 12rpx;
}
.menu-card {
  background: #fff;
  border-radius: 32rpx;
  overflow: hidden;
  box-shadow: 0 8rpx 28rpx rgba(28,34,48,0.05);
}
.menu-item {
  display: flex;
  align-items: center;
  padding: 28rpx 32rpx;
  gap: 24rpx;
}
.menu-item:active {
  background: #FAFBFC;
}
.menu-text {
  flex: 1;
  font-size: 28rpx;
  color: #1A1F36;
  font-weight: 500;
}
.menu-value {
  font-size: 26rpx;
  color: #9AA3B2;
  margin-right: 0;
}
.menu-divider {
  height: 1rpx;
  background: #F2F4F8;
  margin-left: 128rpx;
}

/* ========== 退出登录 ========== */
.logout-section {
  padding: 0 28rpx;
}
.logout-btn {
  background: #fff;
  border-radius: 32rpx;
  padding: 32rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 8rpx 28rpx rgba(28,34,48,0.05);
}
.logout-btn:active {
  transform: scale(0.98);
}
.logout-btn__text {
  font-size: 28rpx;
  font-weight: 600;
  color: #F5483B;
}

/* ========== 底部版权 ========== */
.footer {
  padding: 48rpx 0 32rpx;
  text-align: center;
}
.copyright {
  font-size: 22rpx;
  color: #B8BFCC;
}
</style>
