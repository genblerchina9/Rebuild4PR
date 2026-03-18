<template>
  <view class="login-page">
    <!-- 右上角设置按钮 -->
    <view class="top-actions" :style="{ top: (statusBarPx + 24) + 'px' }">
      <view class="action-btn-group">
        <view class="action-btn">
          <text class="action-icon">&#x1F4DE;</text>
        </view>
        <view class="action-divider"></view>
        <view class="action-btn">
          <text class="action-icon">&#x2699;</text>
        </view>
      </view>
    </view>

    <!-- Logo 区域 -->
    <view class="logo-section">
      <view class="logo-box">
        <view class="logo-icon">
          <view class="icon-grid">
            <view class="icon-dot icon-dot--tl"></view>
            <view class="icon-dot icon-dot--br"></view>
          </view>
        </view>
      </view>
      <text class="app-name">小函云管家</text>
      <text class="app-desc">智慧商业资产管理平台</text>
    </view>

    <!-- 登录按钮 -->
    <view class="login-section">
      <button
        class="login-btn"
        :loading="loading"
        :disabled="loading"
        @tap="handleWxLogin"
      >
        <text class="login-btn__text">{{ loading ? '登录中...' : '微信一键登录' }}</text>
      </button>
      <text class="login-hint">首次登录需绑定系统账号</text>
    </view>

    <!-- 底部版权 -->
    <view class="footer">
      <text class="copyright">© 2026 小函云管家</text>
    </view>
  </view>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useUserStore } from '../../stores/user'

const loading = ref(false)
const statusBarPx = ref(0)

onMounted(() => {
  const sysInfo = uni.getSystemInfoSync()
  statusBarPx.value = sysInfo.statusBarHeight || 0
})

async function handleWxLogin() {
  loading.value = true
  try {
    const loginRes = await new Promise((resolve, reject) => {
      uni.login({
        provider: 'weixin',
        success: resolve,
        fail: reject
      })
    })
    const userStore = useUserStore()
    const result = await userStore.wxLogin(loginRes.code)
    if (result.needBind) {
      uni.navigateTo({ url: '/pages/bind/index?tempToken=' + result.tempToken })
    } else {
      uni.switchTab({ url: '/pages/home/index' })
    }
  } catch (err) {
    uni.showToast({ title: '登录失败，请重试', icon: 'none' })
  } finally {
    loading.value = false
  }
}
</script>

<style lang="scss" scoped>
.login-page {
  min-height: 100vh;
  background: #F4F6FB;
  display: flex;
  flex-direction: column;
  align-items: center;
  position: relative;
  padding: 0 64rpx;
}

/* 右上角操作按钮 */
.top-actions {
  position: absolute;
  right: 32rpx;
  z-index: 10;
}

.action-btn-group {
  display: flex;
  align-items: center;
  gap: 16rpx;
  background: #FFFFFF;
  border: 2rpx solid #E2E8F0;
  border-radius: 64rpx;
  padding: 8rpx 16rpx 8rpx 26rpx;
  box-shadow: 0 2rpx 6rpx rgba(0, 0, 0, 0.1), 0 2rpx 4rpx rgba(0, 0, 0, 0.1);
}

.action-btn {
  display: flex;
  align-items: center;
  justify-content: center;
}

.action-icon {
  font-size: 36rpx;
}

.action-divider {
  width: 2rpx;
  height: 32rpx;
  background: #E2E8F0;
}

/* Logo 区域 */
.logo-section {
  display: flex;
  flex-direction: column;
  align-items: center;
  margin-top: 400rpx;
}

.logo-box {
  width: 192rpx;
  height: 192rpx;
  background: #FFFFFF;
  border-radius: 48rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 16rpx 60rpx rgba(0, 0, 0, 0.04);
  margin-bottom: 40rpx;
}

.logo-icon {
  width: 96rpx;
  height: 96rpx;
  background: #2B68FF;
  border-radius: 20rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
}

.icon-grid {
  position: relative;
  width: 56rpx;
  height: 72rpx;
}

.icon-dot {
  position: absolute;
  width: 28rpx;
  height: 28rpx;
  background: #FFFFFF;
  border-radius: 12rpx;

  &--tl {
    top: 0;
    left: 0;
  }

  &--br {
    bottom: 0;
    right: 0;
    width: 40rpx;
    height: 40rpx;
  }
}

.app-name {
  font-size: 48rpx;
  font-weight: 700;
  color: #1D293D;
  letter-spacing: 2.4rpx;
  margin-bottom: 12rpx;
}

.app-desc {
  font-size: 28rpx;
  color: #90A1B9;
}

/* 登录区域 */
.login-section {
  width: 100%;
  margin-top: 120rpx;
}

.login-btn {
  width: 100%;
  height: 104rpx;
  background: #2B68FF;
  border: none;
  border-radius: 999rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 20rpx 30rpx rgba(43, 127, 255, 0.3), 0 8rpx 12rpx rgba(43, 127, 255, 0.3);
  transition: all 0.2s;

  &::after {
    border: none;
  }

  &:active {
    transform: scale(0.98);
  }

  &[disabled] {
    opacity: 0.7;
  }
}

.login-btn__text {
  font-size: 32rpx;
  font-weight: 500;
  color: #FFFFFF;
  line-height: 48rpx;
}

.login-hint {
  display: block;
  text-align: center;
  margin-top: 32rpx;
  font-size: 24rpx;
  color: #90A1B9;
}

/* 底部版权 */
.footer {
  position: absolute;
  bottom: 64rpx;
  left: 0;
  right: 0;
  text-align: center;
}

.copyright {
  font-size: 22rpx;
  color: #90A1B9;
  line-height: 33rpx;
}
</style>
