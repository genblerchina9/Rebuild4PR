<template>
  <view class="page-container">
    <!-- 自定义导航栏 -->
    <view class="custom-nav" :style="{ paddingTop: statusBarHeight + 'px' }">
      <view class="custom-nav__content">
        <text class="custom-nav__title">我的</text>
      </view>
    </view>

    <!-- 用户信息头部 -->
    <view class="user-header">
      <view class="user-avatar">
        <text class="user-avatar__letter">{{ avatarLetter }}</text>
      </view>
      <view class="user-info">
        <text class="user-name">{{ userStore.realname || userStore.username || '未登录' }}</text>
        <text class="user-role">{{ roleText }}</text>
        <text class="user-org">{{ orgText }}</text>
      </view>
    </view>

    <!-- 基本信息卡片 -->
    <view class="section-card">
      <view class="info-row">
        <text class="info-label">用户名</text>
        <text class="info-value">{{ userStore.username || '-' }}</text>
      </view>
      <view class="info-divider"></view>
      <view class="info-row">
        <text class="info-label">角色</text>
        <text class="info-value">{{ roleText }}</text>
      </view>
      <view class="info-divider"></view>
      <view class="info-row">
        <text class="info-label">部门</text>
        <text class="info-value">{{ deptText }}</text>
      </view>
    </view>

    <!-- 身份切换（仅双身份用户展示） -->
    <view v-if="userStore.hasDualIdentity" class="section-card identity-card">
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
          <text class="identity-option__icon">{{ id === 'STAFF' ? '👔' : '🏪' }}</text>
          <text class="identity-option__label">{{ id === 'STAFF' ? '商管身份' : '商户身份' }}</text>
          <text v-if="isIdentityActive(id)" class="identity-option__check">✓</text>
        </view>
      </view>
    </view>

    <!-- 菜单列表 -->
    <view class="section-card menu-card">
      <view class="menu-item" @tap="handleNotifySetting">
        <text class="menu-icon">&#x1F514;</text>
        <text class="menu-text">通知设置</text>
        <text class="menu-arrow">&#x203A;</text>
      </view>
      <view class="menu-divider"></view>
      <view class="menu-item" @tap="handleUnbind">
        <text class="menu-icon">&#x1F517;</text>
        <text class="menu-text">解绑微信</text>
        <text class="menu-arrow">&#x203A;</text>
      </view>
      <view class="menu-divider"></view>
      <view class="menu-item" @tap="handleAbout">
        <text class="menu-icon">&#x2139;&#xFE0F;</text>
        <text class="menu-text">关于系统</text>
        <text class="menu-arrow">&#x203A;</text>
      </view>
    </view>

    <!-- 退出登录 -->
    <view class="section-card logout-card" @tap="handleLogout">
      <text class="logout-text">退出登录</text>
    </view>

    <!-- 底部版本号 -->
    <view class="footer">
      <text class="version-text">小函云管家 v1.0.0</text>
    </view>
  </view>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useUserStore } from '../../stores/user'
import { wxUnbind } from '../../api/auth'

const userStore = useUserStore()
const statusBarHeight = ref(0)

onMounted(() => {
  const sysInfo = uni.getSystemInfoSync()
  statusBarHeight.value = sysInfo.statusBarHeight || 0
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
    // roles 可能是逗号分隔字符串
    const roleStr = typeof info.roles === 'string' ? info.roles : ''
    return roleStr || '普通用户'
  }
  return '普通用户'
})

// 部门文本
const deptText = computed(() => {
  const info = userStore.userInfo
  return info.deptName || info.dept || '-'
})

// 组织名称
const orgText = computed(() => {
  const info = userStore.userInfo
  return info.orgName || info.organization || ''
})

// 判断身份是否处于激活状态（兼容大小写）
function isIdentityActive(identity) {
  const current = userStore.activeIdentity || userStore.userInfo.userType
  // 兼容 merchant/MERCHANT, STAFF/staff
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
  // 跳转到首页刷新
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
.page-container {
  min-height: 100vh;
  background-color: $bg-page;
  padding-bottom: env(safe-area-inset-bottom);
}

/* ========== 自定义导航栏 ========== */
.custom-nav {
  background-color: $bg-card;
}

.custom-nav__content {
  height: 44px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.custom-nav__title {
  font-size: 34rpx;
  font-weight: 600;
  color: $text-primary;
}

/* ========== 用户信息头部 ========== */
.user-header {
  display: flex;
  align-items: center;
  background-color: $bg-card;
  padding: 48rpx;
  padding-top: 24rpx;
}

.user-avatar {
  width: 120rpx;
  height: 120rpx;
  border-radius: 50%;
  background: $brand-gradient;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.user-avatar__letter {
  font-size: 48rpx;
  font-weight: 700;
  color: $text-white;
}

.user-info {
  margin-left: 32rpx;
  display: flex;
  flex-direction: column;
}

.user-name {
  font-size: 36rpx;
  font-weight: 700;
  color: $text-primary;
  margin-bottom: 8rpx;
}

.user-role {
  font-size: 26rpx;
  color: $text-secondary;
  margin-bottom: 4rpx;
}

.user-org {
  font-size: 24rpx;
  color: $text-muted;
}

/* ========== 通用卡片 ========== */
.section-card {
  background-color: $bg-card;
  border-radius: $radius-md;
  margin: 16rpx 32rpx;
  overflow: hidden;
  box-shadow: $shadow-card;
}

/* ========== 基本信息 ========== */
.info-row {
  display: flex;
  align-items: center;
  padding: 28rpx 32rpx;
}

.info-label {
  width: 160rpx;
  font-size: 28rpx;
  color: $text-secondary;
  flex-shrink: 0;
}

.info-value {
  flex: 1;
  font-size: 28rpx;
  font-weight: 500;
  color: $text-primary;
  text-align: right;
}

.info-divider {
  height: 1px;
  background-color: $bg-page;
  margin-left: 32rpx;
}

/* ========== 身份切换 ========== */
.identity-card {
  margin-top: 24rpx;
}

.identity-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 24rpx 32rpx 16rpx;
}

.identity-title {
  font-size: 26rpx;
  color: $text-secondary;
}

.identity-current {
  font-size: 26rpx;
  color: $brand-primary;
  font-weight: 500;
}

.identity-options {
  display: flex;
  gap: 20rpx;
  padding: 8rpx 32rpx 28rpx;
}

.identity-option {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 24rpx 0;
  border-radius: $radius-md;
  border: 2rpx solid $border-color;
  position: relative;

  &.active {
    border-color: $brand-primary;
    background-color: rgba(64, 158, 255, 0.05);
  }

  &:active {
    opacity: 0.8;
  }
}

.identity-option__icon {
  font-size: 40rpx;
  margin-bottom: 8rpx;
}

.identity-option__label {
  font-size: 26rpx;
  color: $text-primary;
  font-weight: 500;
}

.identity-option__check {
  position: absolute;
  top: 8rpx;
  right: 12rpx;
  font-size: 24rpx;
  color: $brand-primary;
  font-weight: 700;
}

/* ========== 菜单列表 ========== */
.menu-card {
  margin-top: 24rpx;
}

.menu-item {
  display: flex;
  align-items: center;
  padding: 28rpx 32rpx;

  &:active {
    background-color: rgba(0, 0, 0, 0.02);
  }
}

.menu-icon {
  width: 56rpx;
  font-size: 36rpx;
  flex-shrink: 0;
}

.menu-text {
  flex: 1;
  font-size: 28rpx;
  color: $text-primary;
}

.menu-arrow {
  font-size: 32rpx;
  color: $text-muted;
  flex-shrink: 0;
}

.menu-divider {
  height: 1px;
  background-color: $bg-page;
  margin-left: 88rpx;
}

/* ========== 退出登录 ========== */
.logout-card {
  margin-top: 48rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 28rpx 0;

  &:active {
    background-color: rgba(0, 0, 0, 0.02);
  }
}

.logout-text {
  font-size: 28rpx;
  color: $color-danger;
  font-weight: 500;
}

/* ========== 底部版本号 ========== */
.footer {
  display: flex;
  justify-content: center;
  padding: 40rpx 0 32rpx;
}

.version-text {
  font-size: 22rpx;
  color: $text-muted;
}
</style>
