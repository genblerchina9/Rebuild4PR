<template>
  <view class="login-page">
    <!-- ========== 蓝渐变全屏背景 ========== -->
    <view class="bg-gradient" :style="{ paddingTop: statusBarPx + 'px' }">
      <view class="decor-circle decor-circle--1"></view>
      <view class="decor-circle decor-circle--2"></view>

      <!-- 右上角设置按钮 -->
      <view class="top-actions">
        <view class="action-btn-group">
          <view class="action-btn">
            <AppIcon name="phone" color="#FFFFFF" :size="32" />
          </view>
          <view class="action-divider"></view>
          <view class="action-btn">
            <AppIcon name="setting" color="#FFFFFF" :size="32" />
          </view>
        </view>
      </view>

      <!-- Logo 区域 -->
      <view class="logo-section">
        <view class="logo-box">
          <AppIcon name="building" color="#FFFFFF" :size="68" />
        </view>
        <text class="app-name">小函云管家</text>
        <text class="app-desc">智慧商业资产管理平台</text>
      </view>
    </view>

    <!-- ========== 底部白卡 ========== -->
    <view class="bottom-card">
      <!-- 登录按钮 -->
      <view class="login-section">
        <view
          class="login-btn"
          :class="{ disabled: loading }"
          @tap="handleWxLogin"
        >
          <AppIcon name="weixin" color="#FFFFFF" :size="32" />
          <text class="login-btn__text">{{ loading ? '登录中...' : '微信一键登录' }}</text>
        </view>
        <text class="login-hint">首次登录需绑定系统账号</text>
      </view>

      <!-- 协议文字 -->
      <view class="agreement">
        <text class="agreement-text">登录即代表您已阅读并同意</text>
        <view class="agreement-links">
          <text class="agreement-link">《用户协议》</text>
          <text class="agreement-text">和</text>
          <text class="agreement-link">《隐私政策》</text>
        </view>
      </view>

      <!-- 底部版权 -->
      <view class="footer">
        <text class="copyright">© 2026 小函云管家</text>
      </view>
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
}

/* ========== 蓝渐变背景 ========== */
.bg-gradient {
  position: relative;
  background: linear-gradient(160deg, #5B8DEF 0%, #3B6FE0 55%, #2F5BC9 100%);
  padding: 0 48rpx 140rpx;
  border-radius: 0 0 52rpx 52rpx;
  overflow: hidden;
}

.decor-circle {
  position: absolute;
  border-radius: 50%;
  pointer-events: none;
}
.decor-circle--1 {
  width: 360rpx; height: 360rpx;
  top: -120rpx; right: -100rpx;
  background: radial-gradient(circle, rgba(255,255,255,0.16), transparent 70%);
}
.decor-circle--2 {
  width: 240rpx; height: 240rpx;
  top: 200rpx; left: -80rpx;
  background: radial-gradient(circle, rgba(255,255,255,0.08), transparent 70%);
}

/* ========== 右上角按钮 ========== */
.top-actions {
  display: flex;
  justify-content: flex-end;
  padding: 16rpx 0;
  position: relative;
  z-index: 2;
}
.action-btn-group {
  display: flex;
  align-items: center;
  gap: 16rpx;
  background: rgba(255,255,255,0.22);
  border-radius: 64rpx;
  padding: 10rpx 20rpx 10rpx 28rpx;
}
.action-btn {
  display: flex;
  align-items: center;
  justify-content: center;
}
.action-divider {
  width: 2rpx;
  height: 28rpx;
  background: rgba(255,255,255,0.4);
}

/* ========== Logo 区域 ========== */
.logo-section {
  display: flex;
  flex-direction: column;
  align-items: center;
  margin-top: 120rpx;
  position: relative;
  z-index: 2;
}
.logo-box {
  width: 168rpx;
  height: 168rpx;
  background: rgba(255,255,255,0.22);
  border-radius: 44rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 36rpx;
  box-shadow: 0 16rpx 40rpx rgba(0,0,0,0.12);
}
.app-name {
  font-size: 52rpx;
  font-weight: 800;
  color: #fff;
  letter-spacing: 4rpx;
  margin-bottom: 14rpx;
}
.app-desc {
  font-size: 26rpx;
  color: rgba(255,255,255,0.85);
}

/* ========== 底部白卡 ========== */
.bottom-card {
  flex: 1;
  background: #F4F6FB;
  margin-top: -64rpx;
  border-radius: 52rpx 52rpx 0 0;
  padding: 56rpx 48rpx 32rpx;
  position: relative;
  z-index: 3;
  display: flex;
  flex-direction: column;
}

/* ========== 登录区域 ========== */
.login-section {
  margin-bottom: 48rpx;
}
.login-btn {
  width: 100%;
  height: 104rpx;
  background: linear-gradient(135deg, #5B8DEF, #3B6FE0);
  border-radius: 999rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12rpx;
  box-shadow: 0 16rpx 32rpx rgba(59,111,224,0.35);
}
.login-btn.disabled {
  opacity: 0.7;
}
.login-btn:active {
  transform: scale(0.98);
}
.login-btn__text {
  font-size: 32rpx;
  font-weight: 600;
  color: #fff;
}
.login-hint {
  display: block;
  text-align: center;
  margin-top: 28rpx;
  font-size: 24rpx;
  color: #9AA3B2;
}

/* ========== 协议文字 ========== */
.agreement {
  text-align: center;
  margin-top: 16rpx;
}
.agreement-text {
  font-size: 22rpx;
  color: #9AA3B2;
}
.agreement-links {
  margin-top: 6rpx;
}
.agreement-link {
  font-size: 22rpx;
  color: #3B6FE0;
}

/* ========== 底部版权 ========== */
.footer {
  margin-top: auto;
  padding: 32rpx 0 16rpx;
  text-align: center;
}
.copyright {
  font-size: 22rpx;
  color: #B8BFCC;
}
</style>
