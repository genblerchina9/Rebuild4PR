<template>
  <view class="bind-page">
    <!-- 顶部导航栏 -->
    <view class="nav-bar" :style="{ paddingTop: statusBarPx + 'px' }">
      <view class="nav-back" @tap="goBack">
        <text class="nav-back-icon">&#x2190;</text>
      </view>
      <text class="nav-title">绑定账号</text>
      <view class="nav-right">
        <view class="nav-icon-btn">
          <text class="nav-icon">&#x1F4DE;</text>
        </view>
        <view class="nav-divider"></view>
        <view class="nav-icon-btn">
          <text class="nav-icon">&#x2699;</text>
        </view>
      </view>
    </view>

    <!-- 蓝色头部区域 -->
    <view class="header-area">
      <view class="deco-circle deco-circle--1"></view>
      <view class="deco-circle deco-circle--2"></view>
      <view class="header-content">
        <text class="header-title">绑定系统账号</text>
        <text class="header-desc">首次登录请绑定已有的管理系统账号</text>
      </view>
    </view>

    <!-- 表单卡片 -->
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
            :type="showPassword ? 'text' : 'password'"
            v-model="form.password"
            placeholder="请输入登录密码"
            placeholder-class="input-placeholder"
            :disabled="loading"
          />
          <view class="password-toggle" @tap="showPassword = !showPassword">
            <text class="toggle-icon">{{ showPassword ? '&#x1F441;' : '&#x1F441;&#x200D;&#x1F5E8;' }}</text>
          </view>
        </view>
      </view>

      <!-- 微信信息 -->
      <view class="wx-info-group">
        <view class="wx-info-header">
          <text class="wx-info-title">微信信息</text>
          <view class="wx-info-status" :class="{ 'has-info': wxUserInfo.nickName }">
            <text class="wx-info-status__text">{{ wxUserInfo.nickName ? '已获取' : '未获取' }}</text>
          </view>
        </view>
        <view v-if="wxUserInfo.nickName" class="wx-info-content">
          <image class="wx-avatar" :src="wxUserInfo.avatarUrl" mode="aspectFill" />
          <text class="wx-nickname">{{ wxUserInfo.nickName }}</text>
        </view>
        <view v-else class="wx-info-empty">
          <text class="wx-info-tip">需要获取您的微信昵称和头像</text>
        </view>
        <button class="wx-info-btn" @tap="refreshWxUserInfo">
          <text class="wx-info-btn__text">{{ wxUserInfo.nickName ? '重新获取' : '获取微信信息' }}</text>
        </button>
      </view>

      <!-- 绑定按钮 -->
      <button
        class="bind-btn"
        :loading="loading"
        :disabled="loading"
        @tap="handleBind"
      >
        <text class="bind-btn__text">{{ loading ? '绑定中...' : '绑定并登录' }}</text>
      </button>

      <!-- 返回登录 -->
      <view class="back-link" @tap="goBack">
        <text class="back-link__text">&#x2190; 返回登录</text>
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
const statusBarPx = ref(0)
const wxUserInfo = ref({
  nickName: '',
  avatarUrl: ''
})

const form = reactive({
  username: '',
  password: ''
})

// 页面加载
onLoad((options) => {
  const sysInfo = uni.getSystemInfoSync()
  statusBarPx.value = sysInfo.statusBarHeight || 0

  if (options && options.tempToken) {
    tempToken.value = options.tempToken
  }
  getWxUserInfo()
})

// 获取微信用户信息
function getWxUserInfo() {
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
        uni.getUserProfile({
          desc: '用于完善账号信息',
          success: (profileRes) => {
            const userInfo = {
              nickName: profileRes.userInfo.nickName,
              avatarUrl: profileRes.userInfo.avatarUrl
            }
            wxUserInfo.value = userInfo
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
    uni.removeStorageSync('wx_user_info')
    setTimeout(() => {
      uni.switchTab({ url: '/pages/home/index' })
    }, 1000)
  } catch (err) {
    // 错误已在 store 中处理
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
  background: #F4F6FB;
}

/* ========== 顶部导航栏 ========== */
.nav-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 112rpx;
  background: #FFFFFF;
  padding: 0 32rpx;
  box-shadow: 0 2rpx 6rpx rgba(0, 0, 0, 0.1);
  position: relative;
  z-index: 10;
}

.nav-back {
  width: 80rpx;
  height: 80rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}

.nav-back-icon {
  font-size: 48rpx;
  color: #1D293D;
}

.nav-title {
  font-size: 34rpx;
  font-weight: 500;
  color: #1D293D;
}

.nav-right {
  display: flex;
  align-items: center;
  gap: 16rpx;
  background: #FFFFFF;
  border: 2rpx solid #E2E8F0;
  border-radius: 64rpx;
  padding: 8rpx 16rpx 8rpx 26rpx;
  box-shadow: 0 2rpx 6rpx rgba(0, 0, 0, 0.1);
}

.nav-icon-btn {
  display: flex;
  align-items: center;
  justify-content: center;
}

.nav-icon {
  font-size: 36rpx;
}

.nav-divider {
  width: 2rpx;
  height: 32rpx;
  background: #E2E8F0;
}

/* ========== 蓝色头部区域 ========== */
.header-area {
  position: relative;
  background: #2B68FF;
  padding: 48rpx 48rpx 64rpx;
  overflow: hidden;
}

.deco-circle {
  position: absolute;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.1);
  filter: blur(40rpx);

  &--1 {
    width: 512rpx;
    height: 512rpx;
    top: -128rpx;
    right: -128rpx;
  }

  &--2 {
    width: 384rpx;
    height: 384rpx;
    top: 56rpx;
    left: -157rpx;
    filter: blur(48rpx);
  }
}

.header-content {
  position: relative;
  z-index: 2;
  display: flex;
  flex-direction: column;
  gap: 16rpx;
}

.header-title {
  font-size: 48rpx;
  font-weight: 700;
  color: #FFFFFF;
  line-height: 64rpx;
  letter-spacing: 1.2rpx;
}

.header-desc {
  font-size: 24rpx;
  color: #DBEAFE;
  line-height: 32rpx;
}

/* ========== 表单卡片 ========== */
.form-card {
  background: #FFFFFF;
  margin: -32rpx 32rpx 0;
  border-radius: 32rpx;
  padding: 48rpx 48rpx 64rpx;
  box-shadow: 0 2rpx 6rpx rgba(0, 0, 0, 0.1);
  position: relative;
  z-index: 5;
}

/* ========== 表单项 ========== */
.form-group {
  margin-bottom: 48rpx;
}

.input-label {
  display: flex;
  align-items: center;
  margin-bottom: 24rpx;
  gap: 8rpx;
}

.label-icon {
  font-size: 32rpx;
}

.label-text {
  font-size: 28rpx;
  font-weight: 600;
  color: #1D293D;
  line-height: 40rpx;
}

.input-wrapper {
  display: flex;
  align-items: center;
  background: #F8FAFC;
  border-radius: 28rpx;
  padding: 0 34rpx;
  height: 100rpx;
}

.form-input {
  flex: 1;
  height: 100rpx;
  font-size: 28rpx;
  color: #1D293D;
  background: transparent;
}

.input-placeholder {
  color: #90A1B9;
  font-size: 28rpx;
}

.password-toggle {
  padding: 16rpx;
  margin-right: -16rpx;
}

.toggle-icon {
  font-size: 40rpx;
  opacity: 0.5;
}

/* ========== 微信信息区域 ========== */
.wx-info-group {
  background: #F8FAFC;
  border: 2rpx solid #F1F5F9;
  border-radius: 28rpx;
  padding: 42rpx 42rpx;
  margin-bottom: 48rpx;
}

.wx-info-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 32rpx;
}

.wx-info-title {
  font-size: 28rpx;
  font-weight: 600;
  color: #1D293D;
  line-height: 40rpx;
}

.wx-info-status {
  background: #F1F5F9;
  border: 2rpx solid #E2E8F0;
  border-radius: 64rpx;
  padding: 4rpx 16rpx;
  height: 42rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}

.wx-info-status--has-info {
  background: rgba(0, 188, 125, 0.1);
  border-color: #00BC7D;
}

.wx-info-status__text {
  font-size: 20rpx;
  color: #90A1B9;
  line-height: 30rpx;
}

.wx-info-status--has-info .wx-info-status__text {
  color: #00BC7D;
}

.wx-info-content {
  display: flex;
  align-items: center;
  padding: 16rpx 0;
  margin-bottom: 24rpx;
}

.wx-avatar {
  width: 80rpx;
  height: 80rpx;
  border-radius: 50%;
  margin-right: 24rpx;
  background: #E2E8F0;
}

.wx-nickname {
  font-size: 28rpx;
  color: #1D293D;
  font-weight: 500;
}

.wx-info-empty {
  padding: 16rpx 0;
  margin-bottom: 24rpx;
  text-align: center;
}

.wx-info-tip {
  font-size: 24rpx;
  color: #90A1B9;
  line-height: 32rpx;
}

.wx-info-btn {
  height: 84rpx;
  background: #FFFFFF;
  color: #2B68FF;
  border: 2rpx solid #2B68FF;
  border-radius: 28rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 28rpx;
  font-weight: 500;
  transition: all 0.2s;

  &:active {
    opacity: 0.8;
  }

  &::after {
    border: none;
  }
}

.wx-info-btn__text {
  font-size: 28rpx;
  color: #2B68FF;
  font-weight: 500;
  line-height: 40rpx;
}

/* ========== 绑定按钮 ========== */
.bind-btn {
  width: 100%;
  height: 104rpx;
  background: #2B68FF;
  color: #FFFFFF;
  border: none;
  border-radius: 32rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 32rpx;
  font-weight: 500;
  box-shadow: 0 20rpx 30rpx rgba(43, 104, 255, 0.3), 0 8rpx 12rpx rgba(43, 104, 255, 0.3);
  transition: opacity 0.2s;

  &::after {
    border: none;
  }

  &[disabled] {
    opacity: 0.7;
  }
}

.bind-btn__text {
  font-size: 32rpx;
  color: #FFFFFF;
  font-weight: 500;
  line-height: 48rpx;
}

/* ========== 返回链接 ========== */
.back-link {
  display: flex;
  justify-content: center;
  margin-top: 40rpx;
  padding: 16rpx;
}

.back-link__text {
  font-size: 28rpx;
  color: #2B68FF;
  font-weight: 500;
  line-height: 40rpx;
}
</style>
