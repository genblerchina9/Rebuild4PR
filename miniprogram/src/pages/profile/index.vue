<template>
  <view class="profile-page">
    <!-- 顶部标题区 -->
    <view class="profile-header" :style="{ paddingTop: statusBarPx + 'px' }">
      <text class="header-title">我的</text>
    </view>

    <!-- 用户信息卡片 -->
    <view class="user-card">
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

    <!-- 身份切换（仅双身份用户展示） -->
    <view v-if="userStore.hasDualIdentity" class="identity-section">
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
          <view v-if="isIdentityActive(id)" class="identity-option__check">
            <text class="check-icon">✓</text>
          </view>
        </view>
      </view>
    </view>

    <!-- 菜单列表 -->
    <view class="menu-section">
      <!-- 账号与安全 -->
      <view class="menu-group">
        <text class="menu-group-title">账号与安全</text>
        <view class="menu-card">
          <view class="menu-item" @tap="handleNotifySetting">
            <view class="menu-icon-wrap menu-icon--blue">
              <text class="menu-icon">&#x1F514;</text>
            </view>
            <text class="menu-text">通知设置</text>
            <text class="menu-arrow">&#x203A;</text>
          </view>
          <view class="menu-divider"></view>
          <view class="menu-item" @tap="handleUnbind">
            <view class="menu-icon-wrap menu-icon--red">
              <text class="menu-icon">&#x1F517;</text>
            </view>
            <text class="menu-text">解绑微信</text>
            <text class="menu-arrow">&#x203A;</text>
          </view>
        </view>
      </view>

      <!-- 通用设置 -->
      <view class="menu-group">
        <text class="menu-group-title">通用设置</text>
        <view class="menu-card">
          <view class="menu-item">
            <view class="menu-icon-wrap menu-icon--green">
              <text class="menu-icon">&#x1F4CD;</text>
            </view>
            <text class="menu-text">语言设置</text>
            <text class="menu-value">简体中文</text>
            <text class="menu-arrow">&#x203A;</text>
          </view>
          <view class="menu-divider"></view>
          <view class="menu-item">
            <view class="menu-icon-wrap menu-icon--purple">
              <text class="menu-icon">&#x1F504;</text>
            </view>
            <text class="menu-text">清除缓存</text>
            <text class="menu-value">23.5MB</text>
            <text class="menu-arrow">&#x203A;</text>
          </view>
        </view>
      </view>

      <!-- 帮助与反馈 -->
      <view class="menu-group">
        <text class="menu-group-title">帮助与反馈</text>
        <view class="menu-card">
          <view class="menu-item">
            <view class="menu-icon-wrap menu-icon--orange">
              <text class="menu-icon">&#x1F4D6;</text>
            </view>
            <text class="menu-text">使用帮助</text>
            <text class="menu-arrow">&#x203A;</text>
          </view>
          <view class="menu-divider"></view>
          <view class="menu-item">
            <view class="menu-icon-wrap menu-icon--cyan">
              <text class="menu-icon">&#x1F4AC;</text>
            </view>
            <text class="menu-text">意见反馈</text>
            <text class="menu-arrow">&#x203A;</text>
          </view>
        </view>
      </view>

      <!-- 关于 -->
      <view class="menu-group">
        <text class="menu-group-title">关于物管通</text>
        <view class="menu-card">
          <view class="menu-item" @tap="handleAbout">
            <view class="menu-icon-wrap menu-icon--dark">
              <text class="menu-icon">&#x2139;&#xFE0F;</text>
            </view>
            <text class="menu-text">关于系统</text>
            <text class="menu-value">v1.0.0</text>
            <text class="menu-arrow">&#x203A;</text>
          </view>
        </view>
      </view>
    </view>

    <!-- 退出登录 -->
    <view class="logout-section">
      <view class="logout-btn" @tap="handleLogout">
        <text class="logout-btn__text">退出登录</text>
      </view>
    </view>

    <!-- 底部版权 -->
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
  background: #F0F2F5;
  padding-bottom: env(safe-area-inset-bottom);
}

/* ========== 顶部标题区 ========== */
.profile-header {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 96rpx;
  padding: 0 32rpx;
  background: #FFFFFF;
}

.header-title {
  font-size: 34rpx;
  font-weight: 600;
  color: #1D293D;
}

/* ========== 用户信息卡片 ========== */
.user-card {
  display: flex;
  align-items: center;
  background: #FFFFFF;
  margin: 32rpx;
  padding: 40rpx;
  border-radius: 32rpx;
  box-shadow: 0 2rpx 6rpx rgba(0, 0, 0, 0.1), 0 2rpx 4rpx rgba(0, 0, 0, 0.1);
}

.user-avatar {
  width: 120rpx;
  height: 120rpx;
  border-radius: 50%;
  background: linear-gradient(135deg, #155DFC 0%, #193CB8 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.avatar-letter {
  font-size: 48rpx;
  font-weight: 700;
  color: #FFFFFF;
}

.user-info {
  margin-left: 32rpx;
  display: flex;
  flex-direction: column;
  gap: 12rpx;
}

.user-name {
  font-size: 36rpx;
  font-weight: 600;
  color: #1D293D;
}

.user-role-tag {
  display: inline-flex;
  align-self: flex-start;
  padding: 4rpx 16rpx;
  background: #EFF6FF;
  border-radius: 12rpx;
}

.role-tag-text {
  font-size: 22rpx;
  color: #155DFC;
  font-weight: 500;
}

/* ========== 身份切换 ========== */
.identity-section {
  background: #FFFFFF;
  margin: 0 32rpx 32rpx;
  padding: 32rpx;
  border-radius: 32rpx;
  box-shadow: 0 2rpx 6rpx rgba(0, 0, 0, 0.1), 0 2rpx 4rpx rgba(0, 0, 0, 0.1);
}

.identity-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 24rpx;
}

.identity-title {
  font-size: 28rpx;
  font-weight: 600;
  color: #1D293D;
}

.identity-current {
  font-size: 24rpx;
  color: #155DFC;
  font-weight: 500;
}

.identity-options {
  display: flex;
  gap: 24rpx;
}

.identity-option {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 28rpx 0;
  border-radius: 24rpx;
  border: 2rpx solid #E2E8F0;
  position: relative;
  background: #FFFFFF;
  transition: all 0.2s;

  &.active {
    border-color: #155DFC;
    background: #EFF6FF;
  }

  &:active {
    transform: scale(0.98);
  }
}

.identity-option__icon {
  font-size: 44rpx;
  margin-bottom: 12rpx;
}

.identity-option__label {
  font-size: 26rpx;
  color: #1D293D;
  font-weight: 500;
}

.identity-option__check {
  position: absolute;
  top: 12rpx;
  right: 12rpx;
  width: 36rpx;
  height: 36rpx;
  background: #155DFC;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
}

.check-icon {
  font-size: 20rpx;
  color: #FFFFFF;
  font-weight: 700;
}

/* ========== 菜单列表 ========== */
.menu-section {
  padding: 0 32rpx;
}

.menu-group {
  margin-bottom: 32rpx;
}

.menu-group-title {
  font-size: 26rpx;
  font-weight: 600;
  color: #62748E;
  margin-bottom: 16rpx;
  padding-left: 8rpx;
}

.menu-card {
  background: #FFFFFF;
  border-radius: 32rpx;
  overflow: hidden;
  box-shadow: 0 2rpx 6rpx rgba(0, 0, 0, 0.1), 0 2rpx 4rpx rgba(0, 0, 0, 0.1);
}

.menu-item {
  display: flex;
  align-items: center;
  padding: 32rpx;
  transition: background 0.2s;

  &:active {
    background: #F8FAFC;
  }
}

.menu-icon-wrap {
  width: 72rpx;
  height: 72rpx;
  border-radius: 20rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-right: 24rpx;
  flex-shrink: 0;
}

.menu-icon--blue {
  background: #EFF6FF;
  .menu-icon { color: #155DFC; }
}

.menu-icon--red {
  background: #FEF2F2;
  .menu-icon { color: #FB2C36; }
}

.menu-icon--green {
  background: #ECFDF5;
  .menu-icon { color: #00BC7D; }
}

.menu-icon--purple {
  background: #FAF5FF;
  .menu-icon { color: #9333EA; }
}

.menu-icon--orange {
  background: #FFF7ED;
  .menu-icon { color: #EA580C; }
}

.menu-icon--cyan {
  background: #ECFEFF;
  .menu-icon { color: #06B6D4; }
}

.menu-icon--dark {
  background: #F1F5F9;
  .menu-icon { color: #1D293D; }
}

.menu-icon {
  font-size: 32rpx;
}

.menu-text {
  flex: 1;
  font-size: 28rpx;
  color: #1D293D;
  font-weight: 500;
}

.menu-value {
  font-size: 26rpx;
  color: #90A1B9;
  margin-right: 16rpx;
}

.menu-arrow {
  font-size: 32rpx;
  color: #90A1B9;
  flex-shrink: 0;
}

.menu-divider {
  height: 2rpx;
  background: #F0F2F5;
  margin-left: 128rpx;
}

/* ========== 退出登录 ========== */
.logout-section {
  padding: 32rpx 32rpx 0;
}

.logout-btn {
  background: #FFFFFF;
  border-radius: 32rpx;
  padding: 32rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 2rpx 6rpx rgba(0, 0, 0, 0.1), 0 2rpx 4rpx rgba(0, 0, 0, 0.1);

  &:active {
    transform: scale(0.98);
  }
}

.logout-btn__text {
  font-size: 28rpx;
  font-weight: 500;
  color: #FB2C36;
}

/* ========== 底部版权 ========== */
.footer {
  padding: 48rpx 0 32rpx;
  text-align: center;
}

.copyright {
  font-size: 22rpx;
  color: #90A1B9;
}
</style>
