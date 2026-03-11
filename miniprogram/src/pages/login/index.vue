<template>
  <view class="login-page">
    <!-- 背景装饰 -->
    <view class="bg-orb"></view>

    <!-- 主内容区 -->
    <view class="main-content">
      <!-- Logo + 品牌信息 -->
      <view class="logo-area">
        <view class="logo-box">
          <view class="logo-icon">
            <!-- 建筑图标：矩形+门+窗户 -->
            <view class="build-body">
              <view class="build-door"></view>
              <view class="build-window"></view>
            </view>
          </view>
        </view>
        <text class="app-name">物管通</text>
        <text class="app-desc">智慧商业资产管理平台</text>
      </view>

      <!-- 登录按钮 -->
      <view class="login-area">
        <button
          class="login-btn"
          :loading="loading"
          :disabled="loading"
          @tap="handleWxLogin"
        >
          <text class="btn-text">{{ loading ? '登录中...' : '微信一键登录' }}</text>
        </button>
        <text class="login-hint">首次登录需绑定系统账号</text>
      </view>
    </view>

    <!-- 底部 -->
    <view class="footer">
      <text class="copyright">© 2026 物管通</text>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { useUserStore } from '../../stores/user'

const loading = ref(false)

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
  background: linear-gradient(180deg, #F8FAFC 0%, #EEF2F7 100%);
  display: flex;
  flex-direction: column;
  position: relative;
  overflow: hidden;
}

/* 背景装饰 */
.bg-orb {
  position: absolute;
  width: 400rpx;
  height: 400rpx;
  background: radial-gradient(circle, rgba(43, 90, 237, 0.1) 0%, transparent 70%);
  top: -120rpx;
  right: -120rpx;
  border-radius: 50%;
  pointer-events: none;
}

/* 主内容区 */
.main-content {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 80rpx 60rpx;
  position: relative;
  z-index: 1;
}

/* Logo 区域 */
.logo-area {
  display: flex;
  flex-direction: column;
  align-items: center;
  margin-bottom: 80rpx;
}

.logo-box {
  width: 200rpx;
  height: 200rpx;
  border-radius: 48rpx;
  background: rgba(255, 255, 255, 0.7);
  backdrop-filter: blur(20rpx);
  -webkit-backdrop-filter: blur(20rpx);
  border: 1rpx solid rgba(255, 255, 255, 0.5);
  box-shadow: 0 16rpx 64rpx rgba(43, 90, 237, 0.15);
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 40rpx;
}

.logo-icon {
  width: 96rpx;
  height: 96rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}

/* 建筑图标 */
.logo-icon .build-body {
  width: 80rpx;
  height: 64rpx;
  background: #2563EB;
  border-radius: 8rpx;
  position: relative;
  display: flex;
  flex-direction: column;
  justify-content: flex-end;
  align-items: center;
  padding-bottom: 8rpx;
}

.logo-icon .build-door {
  width: 20rpx;
  height: 28rpx;
  background: #fff;
  border-radius: 4rpx 4rpx 0 0;
}

.logo-icon .build-window {
  position: absolute;
  top: 12rpx;
  left: 50%;
  transform: translateX(-50%);
  width: 24rpx;
  height: 16rpx;
  background: rgba(255,255,255,0.8);
  border-radius: 4rpx;
}

.app-name {
  font-size: 64rpx;
  font-weight: 700;
  color: #1A1A2E;
  margin-bottom: 12rpx;
}

.app-desc {
  font-size: 28rpx;
  color: #8E8EA0;
}

/* 登录区域 */
.login-area {
  width: 100%;
}

.login-btn {
  width: 100%;
  height: 96rpx;
  background: linear-gradient(135deg, #2563EB 0%, #3B82F6 100%);
  border: none;
  border-radius: 48rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 8rpx 32rpx rgba(37, 99, 235, 0.3);
  transition: all 0.3s ease;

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

.btn-text {
  font-size: 32rpx;
  font-weight: 600;
  color: #FFFFFF;
  letter-spacing: 4rpx;
}

.login-hint {
  display: block;
  text-align: center;
  margin-top: 32rpx;
  font-size: 24rpx;
  color: #B8B8CC;
}

/* 底部 */
.footer {
  padding: 40rpx;
  text-align: center;
}

.copyright {
  font-size: 24rpx;
  color: #B8B8CC;
}
</style>
