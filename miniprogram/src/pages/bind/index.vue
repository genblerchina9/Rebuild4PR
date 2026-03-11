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

      <!-- 微信信息 -->
      <view class="wx-info-group">
        <view class="wx-info-header">
          <text class="wx-info-title">微信信息</text>
          <text class="wx-info-status" :class="{ 'has-info': wxUserInfo.nickName }">
            {{ wxUserInfo.nickName ? '已获取' : '未获取' }}
          </text>
        </view>
        <view v-if="wxUserInfo.nickName" class="wx-info-content">
          <image class="wx-avatar" :src="wxUserInfo.avatarUrl" mode="aspectFill" />
          <text class="wx-nickname">{{ wxUserInfo.nickName }}</text>
        </view>
        <view v-else class="wx-info-empty">
          <text class="wx-info-tip">需要获取您的微信昵称和头像</text>
        </view>
        <button class="wx-info-btn" @tap="refreshWxUserInfo">
          <text class="wx-info-btn-text">{{ wxUserInfo.nickName ? '重新获取' : '获取微信信息' }}</text>
        </button>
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
const wxUserInfo = ref({
  nickName: '',
  avatarUrl: ''
})

const form = reactive({
  username: '',
  password: ''
})

// 页面加载获取 tempToken
onLoad((options) => {
  if (options && options.tempToken) {
    tempToken.value = options.tempToken
  }
  // 自动获取微信用户信息
  getWxUserInfo()
})

// 获取微信用户信息
function getWxUserInfo() {
  // 尝试从本地存储获取之前保存的用户信息
  const savedUserInfo = uni.getStorageSync('wx_user_info')
  if (savedUserInfo) {
    wxUserInfo.value = savedUserInfo
  }
}

// 重新获取微信用户信息
function refreshWxUserInfo() {
  uni.showModal({
    title: '获取微信信息',
    content: '需要获取您的微信昵称和头像，用于完善账号信息',
    success: (res) => {
      if (res.confirm) {
        // 调用微信 API 获取用户信息
        uni.getUserProfile({
          desc: '用于完善账号信息',
          success: (profileRes) => {
            const userInfo = {
              nickName: profileRes.userInfo.nickName,
              avatarUrl: profileRes.userInfo.avatarUrl
            }
            wxUserInfo.value = userInfo
            // 保存到本地存储
            uni.setStorageSync('wx_user_info', userInfo)
            uni.showToast({ title: '获取成功', icon: 'success' })
          },
          fail: () => {
            uni.showToast({ title: '获取失败', icon: 'none' })
          }
        })
      }
    }
  })
}

async function handleBind() {
  if (!form.username || !form.password) {
    uni.showToast({ title: '请填写用户名和密码', icon: 'none' })
    return
  }

  // 如果没有微信用户信息，提示用户获取
  if (!wxUserInfo.value.nickName) {
    uni.showModal({
      title: '获取微信信息',
      content: '建议获取您的微信昵称和头像，是否现在获取？',
      success: (res) => {
        if (res.confirm) {
          refreshWxUserInfo()
        }
      }
    })
    return
  }

  loading.value = true
  try {
    const userStore = useUserStore()
    await userStore.wxBind({
      tempToken: tempToken.value,
      username: form.username,
      password: form.password,
      wxNickname: wxUserInfo.value.nickName,
      wxAvatar: wxUserInfo.value.avatarUrl
    })
    uni.showToast({ title: '绑定成功', icon: 'success' })
    // 清除本地存储的微信用户信息
    uni.removeStorageSync('wx_user_info')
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

/* ========== 微信信息区域 ========== */
.wx-info-group {
  margin-top: 40rpx;
  padding: 32rpx;
  background-color: $bg-page;
  border-radius: $radius-md;
  border: 2rpx solid $border-color;
}

.wx-info-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 24rpx;
}

.wx-info-title {
  font-size: $font-md;
  font-weight: 600;
  color: $text-primary;
}

.wx-info-status {
  font-size: $font-xs;
  padding: 8rpx 20rpx;
  border-radius: $radius-full;
  background-color: $bg-page;
  color: $text-muted;
  border: 2rpx solid $border-color;

  &.has-info {
    background-color: rgba(0, 196, 140, 0.1);
    color: #00c48c;
    border-color: #00c48c;
  }
}

.wx-info-content {
  display: flex;
  align-items: center;
  padding: 24rpx 0;
}

.wx-avatar {
  width: 80rpx;
  height: 80rpx;
  border-radius: 50%;
  margin-right: 24rpx;
  background-color: $bg-page;
}

.wx-nickname {
  font-size: $font-md;
  color: $text-primary;
  font-weight: 500;
}

.wx-info-empty {
  padding: 24rpx 0;
  text-align: center;
}

.wx-info-tip {
  font-size: $font-sm;
  color: $text-muted;
}

.wx-info-btn {
  margin-top: 24rpx;
  height: 72rpx;
  background-color: $bg-card;
  color: $brand-primary;
  border: 2rpx solid $brand-primary;
  border-radius: $radius-md;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: $font-md;
  font-weight: 500;
  transition: all 0.2s;

  &:active {
    opacity: 0.8;
  }

  &::after {
    border: none;
  }
}

.wx-info-btn-text {
  font-size: $font-md;
  color: $brand-primary;
  font-weight: 500;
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
