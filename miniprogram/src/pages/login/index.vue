<template>
  <view class="login-page">
    <!-- 品牌渐变头部区域 -->
    <view class="header-area">
      <!-- 装饰圆 -->
      <view class="deco-circle deco-circle--1"></view>
      <view class="deco-circle deco-circle--2"></view>
      <view class="deco-circle deco-circle--3"></view>

      <!-- Logo + 品牌信息 -->
      <view class="brand-section">
        <view class="logo-box">
          <text class="logo-icon">&#x1F3E2;</text>
        </view>
        <text class="app-name">小函云管家</text>
        <text class="app-desc">智慧商业移动服务平台</text>
      </view>

      <!-- 波浪分界线 (CSS模拟) -->
      <view class="wave-divider">
        <view class="wave-layer wave-layer--1"></view>
        <view class="wave-layer wave-layer--2"></view>
      </view>
    </view>

    <!-- 功能图标区域 -->
    <view class="features-section">
      <view class="feature-grid">
        <view class="feature-item" v-for="item in features" :key="item.label">
          <view class="feature-icon" :style="{ backgroundColor: item.bgColor }">
            <text class="feature-emoji">{{ item.icon }}</text>
          </view>
          <text class="feature-label">{{ item.label }}</text>
        </view>
      </view>
    </view>

    <!-- 微信登录按钮 -->
    <view class="login-section">
      <button
        class="wx-login-btn"
        :loading="loading"
        :disabled="loading"
        @tap="handleWxLogin"
      >
        <text v-if="!loading" class="wx-icon">&#xe60a;</text>
        <text class="wx-btn-text">{{ loading ? '登录中...' : '微信一键登录' }}</text>
      </button>
      <text class="login-hint">首次登录需绑定系统账号</text>
    </view>

    <!-- 底部版本号 -->
    <view class="footer">
      <text class="version-text">v1.0.0</text>
    </view>
  </view>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useUserStore } from '../../stores/user'

const loading = ref(false)

const features = reactive([
  { icon: '\uD83D\uDCCB', label: '工单管理', bgColor: 'rgba(43, 90, 237, 0.10)' },
  { icon: '\u2705', label: '审批流转', bgColor: 'rgba(0, 196, 140, 0.10)' },
  { icon: '\uD83D\uDCB0', label: '收付管理', bgColor: 'rgba(255, 184, 0, 0.10)' },
  { icon: '\uD83C\uDFD7', label: '开业筹备', bgColor: 'rgba(255, 107, 53, 0.10)' }
])

async function handleWxLogin() {
  loading.value = true
  try {
    // 1. 调用 wx.login 获取 code
    const loginRes = await new Promise((resolve, reject) => {
      uni.login({
        provider: 'weixin',
        success: resolve,
        fail: reject
      })
    })
    // 2. 发送 code 到后端
    const userStore = useUserStore()
    const result = await userStore.wxLogin(loginRes.code)
    // 3. 判断是否需要绑定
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
  background-color: $bg-page;
  display: flex;
  flex-direction: column;
  position: relative;
  overflow: hidden;
}

/* ========== 顶部渐变区域 ========== */
.header-area {
  position: relative;
  width: 100%;
  height: 40vh;
  background: $brand-gradient;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
}

/* 装饰圆 */
.deco-circle {
  position: absolute;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.08);

  &--1 {
    width: 300rpx;
    height: 300rpx;
    top: -60rpx;
    right: -80rpx;
  }

  &--2 {
    width: 200rpx;
    height: 200rpx;
    bottom: 80rpx;
    left: -60rpx;
  }

  &--3 {
    width: 140rpx;
    height: 140rpx;
    top: 100rpx;
    left: 200rpx;
    background: rgba(255, 255, 255, 0.05);
  }
}

/* 品牌信息 */
.brand-section {
  display: flex;
  flex-direction: column;
  align-items: center;
  z-index: 2;
  padding-bottom: 40rpx;
}

.logo-box {
  width: 144rpx;
  height: 144rpx;
  border-radius: 32rpx;
  background: $glass-bg;
  backdrop-filter: $glass-blur;
  -webkit-backdrop-filter: $glass-blur;
  border: $glass-border;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 24rpx;
}

.logo-icon {
  font-size: 64rpx;
}

.app-name {
  font-size: 48rpx;
  font-weight: 700;
  color: $text-white;
  letter-spacing: 6rpx;
  margin-bottom: 12rpx;
}

.app-desc {
  font-size: 24rpx;
  color: rgba(255, 255, 255, 0.7);
  letter-spacing: 2rpx;
}

/* 波浪分界线 */
.wave-divider {
  position: absolute;
  bottom: -2rpx;
  left: 0;
  width: 100%;
  height: 60rpx;
  z-index: 3;
}

.wave-layer {
  position: absolute;
  bottom: 0;
  left: 0;
  width: 200%;
  height: 100%;

  &--1 {
    background:
      radial-gradient(ellipse at 25% 0%, transparent 50%, $bg-page 51%),
      radial-gradient(ellipse at 75% 0%, transparent 50%, $bg-page 51%);
    background-size: 50% 100%;
    background-position: 0 0, 50% 0;
    background-repeat: no-repeat;
    opacity: 0.5;
    bottom: 6rpx;
  }

  &--2 {
    background:
      radial-gradient(ellipse at 25% 0%, transparent 50%, $bg-page 51%),
      radial-gradient(ellipse at 75% 0%, transparent 50%, $bg-page 51%);
    background-size: 50% 100%;
    background-position: 0 0, 50% 0;
    background-repeat: no-repeat;
  }
}

/* ========== 功能图标区域 ========== */
.features-section {
  flex: 1;
  padding: 60rpx 48rpx 0;
}

.feature-grid {
  display: flex;
  justify-content: space-between;
}

.feature-item {
  display: flex;
  flex-direction: column;
  align-items: center;
}

.feature-icon {
  width: 108rpx;
  height: 108rpx;
  border-radius: $radius-md;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 16rpx;
}

.feature-emoji {
  font-size: 48rpx;
}

.feature-label {
  font-size: $font-sm;
  color: $text-secondary;
}

/* ========== 登录按钮区域 ========== */
.login-section {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 40rpx 0 24rpx;
}

.wx-login-btn {
  width: 520rpx;
  height: 96rpx;
  background-color: #07C160;
  color: $text-white;
  border: none;
  border-radius: 48rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: $font-lg;
  font-weight: 600;
  letter-spacing: 2rpx;
  box-shadow: 0 8rpx 24rpx rgba(7, 193, 96, 0.3);
  transition: opacity 0.2s;

  &::after {
    border: none;
  }

  &[disabled] {
    opacity: 0.7;
    background-color: #07C160;
    color: $text-white;
  }
}

.wx-icon {
  font-family: 'iconfont';
  font-size: 44rpx;
  margin-right: 12rpx;
}

.wx-btn-text {
  font-size: $font-lg;
  color: $text-white;
  font-weight: 600;
}

.login-hint {
  font-size: $font-xs;
  color: $text-muted;
  margin-top: 24rpx;
}

/* ========== 底部版本号 ========== */
.footer {
  padding-bottom: 60rpx;
  display: flex;
  justify-content: center;
}

.version-text {
  font-size: $font-xs;
  color: $text-muted;
}
</style>
