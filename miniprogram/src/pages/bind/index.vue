<template>
  <view class="bind-page">
    <!-- 渐变头部 -->
    <view class="header-area">
      <view class="deco-circle deco-circle--1"></view>
      <view class="deco-circle deco-circle--2"></view>
      <view class="header-content">
        <text class="header-title">绑定系统账号</text>
        <text class="header-desc">首次登录请绑定已有的管理系统账号</text>
      </view>
    </view>

    <!-- 表单区域 -->
    <view class="form-card">
      <!-- 用户名 -->
      <view class="form-group">
        <view class="input-label">
          <text class="label-icon">&#x1F464;</text>
          <text class="label-text">用户名</text>
        </view>
        <view class="input-wrapper">
          <input
            class="form-input"
            type="text"
            v-model="form.username"
            placeholder="请输入系统登录用户名"
            placeholder-class="input-placeholder"
            :disabled="loading"
          />
        </view>
      </view>

      <!-- 密码 -->
      <view class="form-group">
        <view class="input-label">
          <text class="label-icon">&#x1F512;</text>
          <text class="label-text">密码</text>
        </view>
        <view class="input-wrapper">
          <input
            class="form-input"
            type="text"
            :password="!showPassword"
            v-model="form.password"
            placeholder="请输入登录密码"
            placeholder-class="input-placeholder"
            :disabled="loading"
          />
          <view class="password-toggle" @tap="showPassword = !showPassword">
            <text class="toggle-icon">{{ showPassword ? '\uD83D\uDC41' : '\uD83D\uDC41\u200D\uD83D\uDDE8' }}</text>
          </view>
        </view>
      </view>

      <!-- 绑定按钮 -->
      <button
        class="bind-btn"
        :loading="loading"
        :disabled="loading"
        @tap="handleBind"
      >
        <text class="bind-btn-text">{{ loading ? '绑定中...' : '绑定并登录' }}</text>
      </button>

      <!-- 返回登录 -->
      <view class="back-link" @tap="goBack">
        <text class="back-text">&#x2190; 返回登录</text>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { useUserStore } from '../../stores/user'

const loading = ref(false)
const showPassword = ref(false)
const tempToken = ref('')

const form = reactive({
  username: '',
  password: ''
})

// 页面加载获取 tempToken
onLoad((options) => {
  if (options && options.tempToken) {
    tempToken.value = options.tempToken
  }
})

async function handleBind() {
  if (!form.username || !form.password) {
    uni.showToast({ title: '请填写用户名和密码', icon: 'none' })
    return
  }
  loading.value = true
  try {
    const userStore = useUserStore()
    await userStore.wxBind({
      tempToken: tempToken.value,
      username: form.username,
      password: form.password
    })
    uni.showToast({ title: '绑定成功', icon: 'success' })
    setTimeout(() => {
      uni.switchTab({ url: '/pages/home/index' })
    }, 1000)
  } catch (err) {
    // err.message 已包含后端返回的具体错误（如"您没有移动端访问权限"）
  } finally {
    loading.value = false
  }
}

function goBack() {
  uni.navigateBack({
    fail: () => {
      uni.reLaunch({ url: '/pages/login/index' })
    }
  })
}
</script>

<style lang="scss" scoped>
.bind-page {
  min-height: 100vh;
  background-color: $bg-page;
  display: flex;
  flex-direction: column;
}

/* ========== 渐变头部 ========== */
.header-area {
  position: relative;
  width: 100%;
  padding: 120rpx 48rpx 60rpx;
  background: $brand-gradient;
  overflow: hidden;
}

.deco-circle {
  position: absolute;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.08);

  &--1 {
    width: 240rpx;
    height: 240rpx;
    top: -40rpx;
    right: -60rpx;
  }

  &--2 {
    width: 160rpx;
    height: 160rpx;
    bottom: 20rpx;
    left: -40rpx;
  }
}

.header-content {
  position: relative;
  z-index: 2;
}

.header-title {
  display: block;
  font-size: $font-xxl;
  font-weight: 700;
  color: $text-white;
  margin-bottom: 12rpx;
}

.header-desc {
  display: block;
  font-size: $font-md;
  color: rgba(255, 255, 255, 0.7);
}

/* ========== 表单区域 ========== */
.form-card {
  position: relative;
  margin-top: -24rpx;
  background-color: $bg-card;
  border-radius: $radius-md $radius-md 0 0;
  padding: 60rpx 48rpx 80rpx;
  flex: 1;
  z-index: 3;
}

.form-group {
  margin-bottom: 40rpx;
}

.input-label {
  display: flex;
  align-items: center;
  margin-bottom: 16rpx;
}

.label-icon {
  font-size: 32rpx;
  margin-right: 12rpx;
}

.label-text {
  font-size: $font-md;
  font-weight: 600;
  color: $text-primary;
}

.input-wrapper {
  display: flex;
  align-items: center;
  background-color: $bg-page;
  border: 2rpx solid $border-color;
  border-radius: $radius-sm;
  padding: 0 24rpx;
  height: 96rpx;
  transition: border-color 0.2s;

  &:focus-within {
    border-color: $brand-primary;
  }
}

.form-input {
  flex: 1;
  height: 96rpx;
  font-size: $font-md;
  color: $text-primary;
  background: transparent;
}

.input-placeholder {
  color: $text-muted;
  font-size: $font-md;
}

.password-toggle {
  padding: 12rpx;
  margin-right: -12rpx;
}

.toggle-icon {
  font-size: 36rpx;
  opacity: 0.5;
}

/* ========== 绑定按钮 ========== */
.bind-btn {
  width: 100%;
  height: 96rpx;
  background: $brand-gradient;
  color: $text-white;
  border: none;
  border-radius: $radius-full;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: $font-lg;
  font-weight: 600;
  letter-spacing: 2rpx;
  box-shadow: $shadow-btn;
  margin-top: 60rpx;
  transition: opacity 0.2s;

  &::after {
    border: none;
  }

  &[disabled] {
    opacity: 0.7;
    background: $brand-gradient;
    color: $text-white;
  }
}

.bind-btn-text {
  font-size: $font-lg;
  color: $text-white;
  font-weight: 600;
}

/* ========== 返回链接 ========== */
.back-link {
  display: flex;
  justify-content: center;
  margin-top: 40rpx;
  padding: 16rpx;
}

.back-text {
  font-size: $font-md;
  color: $brand-primary;
  font-weight: 500;
}
</style>
