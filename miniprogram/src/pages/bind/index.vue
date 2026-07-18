<template>
  <view class="bind-page">
    <!-- ========== 橙渐变标题头 ========== -->
    <view class="grad-head" :style="{ paddingTop: (statusBarPx + 12) + 'px' }">
      <view class="decor"></view>
      <view class="head-back" @tap="goBack">
        <AppIcon name="arrowLeft" color="#FFFFFF" :size="40" />
      </view>
      <view class="g-title">绑定系统账号</view>
      <view class="g-sub">首次登录请绑定已有的管理系统账号</view>
    </view>

    <!-- ========== 微信信息卡 ========== -->
    <view class="wx-card">
      <view class="wx-header">
        <text class="wx-title">微信信息</text>
        <view class="wx-status" :class="{ 'has-info': wxUserInfo.nickName }">
          <text class="wx-status-text">{{ wxUserInfo.nickName ? '已获取' : '未获取' }}</text>
        </view>
      </view>
      <view v-if="wxUserInfo.nickName" class="wx-content">
        <image class="wx-avatar" :src="wxUserInfo.avatarUrl" mode="aspectFill" />
        <text class="wx-nickname">{{ wxUserInfo.nickName }}</text>
      </view>
      <view v-else class="wx-empty">
        <text class="wx-tip">需要获取您的微信昵称和头像</text>
      </view>
      <view class="wx-btn" @tap="refreshWxUserInfo">
        <text>{{ wxUserInfo.nickName ? '重新获取' : '获取微信信息' }}</text>
      </view>
    </view>

    <!-- ========== 表单卡 ========== -->
    <view class="form-card">
      <view class="card-title">账号信息</view>

      <!-- 用户名 -->
      <view class="form-item">
        <text class="form-label">用户名 <text class="req">*</text></text>
        <input
          class="form-input"
          type="text"
          v-model="form.username"
          placeholder="请输入系统登录用户名"
          placeholder-class="ph"
          :disabled="loading"
        />
      </view>

      <!-- 密码 -->
      <view class="form-item">
        <text class="form-label">密码 <text class="req">*</text></text>
        <view class="pwd-wrap">
          <input
            class="form-input pwd-input"
            :type="showPassword ? 'text' : 'password'"
            :password="!showPassword"
            v-model="form.password"
            placeholder="请输入登录密码"
            placeholder-class="ph"
            :disabled="loading"
          />
          <view class="pwd-toggle" @tap="showPassword = !showPassword">
            <AppIcon :name="showPassword ? 'eye' : 'eyeOff'" color="#3C3C43" :size="36" />
          </view>
        </view>
      </view>
    </view>

    <!-- ========== 底部绑定按钮 ========== -->
    <view class="bottom-bar">
      <view
        class="bind-btn"
        :class="{ disabled: loading }"
        @tap="handleBind"
      >
        <text>{{ loading ? '绑定中...' : '绑定并登录' }}</text>
      </view>
      <view class="back-link" @tap="goBack">
        <AppIcon name="arrowLeft" color="#8E8EA0" :size="28" />
        <text class="back-link-text">返回登录</text>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { useUserStore } from '../../stores/user'

const loading = ref(false)
const showPassword = ref(false)
const statusBarPx = ref(0)
const tempToken = ref('')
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
  if (options && options.tempToken) {
    tempToken.value = options.tempToken
  }
  getWxUserInfo()
})

onMounted(() => {
  const sysInfo = uni.getSystemInfoSync()
  statusBarPx.value = sysInfo.statusBarHeight || 0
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
  padding-bottom: env(safe-area-inset-bottom);
}

/* ========== 橙渐变标题头 ========== */
.grad-head {
  position: relative;
  background: linear-gradient(160deg, #34D399 0%, #10B981 100%);
  padding: 16rpx 36rpx 56rpx;
  border-radius: 0 0 52rpx 52rpx;
  overflow: hidden;
}
.decor {
  position: absolute;
  top: -120rpx; right: -80rpx;
  width: 320rpx; height: 320rpx;
  background: radial-gradient(circle, rgba(255,255,255,0.18), transparent 70%);
  border-radius: 50%;
}
.head-back {
  position: relative;
  z-index: 2;
  width: 64rpx; height: 64rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}
.g-title {
  font-size: 44rpx;
  font-weight: 800;
  color: #fff;
  position: relative;
  z-index: 2;
  margin-top: 8rpx;
}
.g-sub {
  font-size: 24rpx;
  color: rgba(255,255,255,0.9);
  margin-top: 10rpx;
  position: relative;
  z-index: 2;
}

/* ========== 微信信息卡 ========== */
.wx-card {
  background: #fff;
  border-radius: 32rpx;
  margin: 28rpx;
  padding: 32rpx;
  box-shadow: 0 8rpx 28rpx rgba(28,34,48,0.05);
}
.wx-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 24rpx;
}
.wx-title {
  font-size: 30rpx;
  font-weight: 700;
  color: #1A1F36;
}
.wx-status {
  padding: 6rpx 20rpx;
  border-radius: 32rpx;
  background: #F2F4F8;
}
.wx-status.has-info {
  background: #EAFBEF;
}
.wx-status-text {
  font-size: 22rpx;
  color: #9AA3B2;
}
.wx-status.has-info .wx-status-text {
  color: #33A45E;
}
.wx-content {
  display: flex;
  align-items: center;
  padding: 16rpx 0;
  margin-bottom: 24rpx;
}
.wx-avatar {
  width: 84rpx; height: 84rpx;
  border-radius: 50%;
  margin-right: 24rpx;
  background: #F2F4F8;
}
.wx-nickname {
  font-size: 30rpx;
  color: #1A1F36;
  font-weight: 500;
}
.wx-empty {
  padding: 24rpx 0;
  margin-bottom: 24rpx;
  text-align: center;
}
.wx-tip {
  font-size: 26rpx;
  color: #9AA3B2;
}
.wx-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 80rpx;
  background: #FFF1E0;
  color: #10B981;
  border-radius: 14rpx;
  font-size: 28rpx;
  font-weight: 600;
  border: 1.5rpx solid #FFD8B8;
}

/* ========== 表单卡 ========== */
.form-card {
  background: #fff;
  border-radius: 32rpx;
  margin: 0 28rpx 28rpx;
  padding: 32rpx;
  box-shadow: 0 8rpx 28rpx rgba(28,34,48,0.05);
}
.card-title {
  font-size: 30rpx;
  font-weight: 700;
  color: #1A1F36;
  margin-bottom: 24rpx;
  display: flex;
  align-items: center;
}
.card-title::before {
  content: '';
  width: 8rpx; height: 28rpx;
  background: #10B981;
  border-radius: 6rpx;
  margin-right: 14rpx;
}

.form-item {
  margin-bottom: 28rpx;
}
.form-item:last-child {
  margin-bottom: 0;
}
.form-label {
  display: block;
  font-size: 26rpx;
  font-weight: 500;
  color: #5A6273;
  margin-bottom: 14rpx;
}
.req {
  color: #F5483B;
}
.form-input {
  width: 100%;
  height: 88rpx;
  border: 1.5rpx solid #E5E8EE;
  border-radius: 12rpx;
  padding: 0 24rpx;
  font-size: 28rpx;
  color: #1A1F36;
  background: #FAFBFC;
  box-sizing: border-box;
}
.ph {
  color: #B8BFCC;
  font-size: 28rpx;
}
.pwd-wrap {
  position: relative;
}
.pwd-input {
  padding-right: 88rpx;
}
.pwd-toggle {
  position: absolute;
  right: 20rpx;
  top: 50%;
  transform: translateY(-50%);
  width: 56rpx; height: 56rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}
/* ========== 底部操作栏 ========== */
.bottom-bar {
  padding: 16rpx 36rpx 32rpx;
}
.bind-btn {
  width: 100%;
  height: 96rpx;
  background: linear-gradient(135deg, #34D399, #10B981);
  border-radius: 14rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 32rpx;
  font-weight: 600;
  box-shadow: 0 12rpx 28rpx rgba(16,185,129,0.32);
}
.bind-btn.disabled {
  opacity: 0.7;
}
.bind-btn:active {
  opacity: 0.85;
}
.back-link {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8rpx;
  margin-top: 24rpx;
  padding: 16rpx;
}
.back-link-text {
  font-size: 26rpx;
  color: #10B981;
  font-weight: 500;
}
</style>
