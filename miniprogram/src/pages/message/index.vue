<template>
  <view class="page-container">
    <!-- 导航栏右侧操作 -->
    <view class="nav-actions">
      <text
        class="read-all-btn"
        :class="{ 'read-all-btn--disabled': !hasUnread }"
        @tap="handleReadAll"
      >全部已读</text>
    </view>

    <!-- 加载状态 -->
    <view v-if="loading" class="loading-wrapper">
      <view class="loading-spinner"></view>
      <text class="loading-text">加载中...</text>
    </view>

    <!-- 消息列表 -->
    <scroll-view
      v-else-if="notifications.length > 0"
      class="message-list"
      scroll-y
      :style="{ height: scrollHeight + 'px' }"
    >
      <view
        v-for="(items, groupKey) in groupedNotifications"
        :key="groupKey"
        class="message-group"
      >
        <!-- 日期分组标题 -->
        <view class="group-title">
          <text class="group-title__text">{{ groupKey }}</text>
        </view>

        <!-- 消息项 -->
        <view class="message-card">
          <view
            v-for="(item, idx) in items"
            :key="item.id"
            class="message-item"
            :class="{ 'message-item--unread': item.readStatus === 0 }"
            @tap="handleRead(item)"
          >
            <!-- 未读红点 -->
            <view v-if="item.readStatus === 0" class="unread-dot"></view>

            <!-- 类型图标 -->
            <view class="message-icon" :style="{ backgroundColor: getTypeStyle(item.type).bgColor }">
              <text class="message-icon__emoji">{{ getTypeStyle(item.type).icon }}</text>
            </view>

            <!-- 内容 -->
            <view class="message-content">
              <text class="message-title">{{ item.title }}</text>
              <text class="message-desc">{{ item.content }}</text>
            </view>

            <!-- 时间 -->
            <view class="message-time">
              <text class="message-time__text">{{ formatMessageTime(item.createTime) }}</text>
            </view>

            <!-- 分隔线 -->
            <view v-if="idx < items.length - 1" class="message-divider"></view>
          </view>
        </view>
      </view>
    </scroll-view>

    <!-- 空状态 -->
    <view v-else class="empty-state">
      <text class="empty-icon">&#x1F4ED;</text>
      <text class="empty-text">暂无消息</text>
    </view>
  </view>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { onPullDownRefresh, onShow } from '@dcloudio/uni-app'
import { useAppStore } from '../../stores/app'
import { useUserStore } from '../../stores/user'
import { getNotifications, markAsRead, markAllRead } from '../../api/notification'
import { formatDate } from '../../utils/format'

const appStore = useAppStore()
const userStore = useUserStore()

// 商户角色允许查看的通知类型
const MERCHANT_ALLOWED_BIZ_TYPES = ['WORK_ORDER', 'BILLING', 'RENOVATION']

const notifications = ref([])
const loading = ref(false)
const scrollHeight = ref(0)

onMounted(() => {
  // 计算可滚动区域高度
  const sysInfo = uni.getSystemInfoSync()
  const navBarHeight = 44
  const statusBarHeight = sysInfo.statusBarHeight || 0
  // 消息页使用默认导航栏, 额外扣减 nav-actions 高度(36px)
  scrollHeight.value = sysInfo.windowHeight - 36
  loadNotifications()
})

async function loadNotifications() {
  loading.value = true
  try {
    const res = await getNotifications({ page: 1, size: 50 })
    let list = res.data?.records || []

    // 商户身份：前端过滤通知类型
    if (userStore.isMerchant) {
      list = list.filter(item => MERCHANT_ALLOWED_BIZ_TYPES.includes(item.bizType))
    }

    notifications.value = list
  } catch (e) {
    // 静默处理，显示空列表
  } finally {
    loading.value = false
  }
}

// 每次页面显示时刷新（解决切换身份后通知不更新的问题）
onShow(() => {
  loadNotifications()
})

// 是否有未读消息
const hasUnread = computed(() => {
  return notifications.value.some(n => n.readStatus === 0)
})

// 按日期分组
const groupedNotifications = computed(() => {
  const groups = {}
  const today = new Date().toDateString()
  const yesterday = new Date(Date.now() - 86400000).toDateString()

  notifications.value.forEach(item => {
    const d = new Date(item.createTime)
    let key
    if (d.toDateString() === today) key = '今天'
    else if (d.toDateString() === yesterday) key = '昨天'
    else key = formatDate(item.createTime, 'MM-DD')

    if (!groups[key]) groups[key] = []
    groups[key].push(item)
  })
  return groups
})

// 根据通知类型返回图标和背景色
function getTypeStyle(type) {
  const map = {
    'APPROVAL': { icon: '\u2705', bgColor: '#E6FFF5' },
    'BUSINESS': { icon: '\uD83D\uDCCB', bgColor: '#E8EEFF' },
    'SYSTEM': { icon: '\u26A0\uFE0F', bgColor: '#FFE8EB' },
  }
  // 按关键字匹配
  if (!type) return map['BUSINESS']
  const upper = type.toUpperCase()
  if (upper.includes('APPROV') || upper.includes('TASK')) return map['APPROVAL']
  if (upper.includes('OVERDUE') || upper.includes('EXPIR')) return map['SYSTEM']
  if (upper.includes('RENOVATION') || upper.includes('OPEN')) {
    return { icon: '\uD83C\uDFD7\uFE0F', bgColor: '#FFF8E6' }
  }
  return map['BUSINESS']
}

// 格式化消息时间 (只显示时:分)
function formatMessageTime(time) {
  if (!time) return ''
  const d = new Date(time)
  const hours = String(d.getHours()).padStart(2, '0')
  const minutes = String(d.getMinutes()).padStart(2, '0')
  return hours + ':' + minutes
}

// 将后端通知链接映射为小程序页面路径
function resolveMiniLink(link) {
  if (!link) return ''
  // 提取 query 参数中的 id
  const idMatch = link.match(/[?&]id=([^&]+)/)
  const id = idMatch ? idMatch[1] : ''

  // Web路由 → 小程序路径映射
  if (link.includes('workflow/todo') || link.includes('workflow/done')) {
    return '/pages/workorder/list'
  }
  if (link.includes('/workorder/') && id) {
    return '/pagesWorkorder/workorder/detail?id=' + id
  }
  if (link.includes('/contract/') && id) {
    return '/pagesBusiness/contract/list'
  }
  if (link.includes('/intention/') && id) {
    return '/pagesBusiness/intention/detail?id=' + id
  }
  if (link.includes('/renovation/') && id) {
    return '/pagesBusiness/renovation/detail?id=' + id
  }
  if (link.includes('/billing/') || link.includes('/payment/')) {
    return '/pagesBusiness/finance/overview'
  }
  // 无法映射的链接不跳转
  return ''
}

// 点击消息项
async function handleRead(item) {
  if (item.readStatus === 0) {
    try {
      await markAsRead(item.id)
      item.readStatus = 1
      appStore.loadUnreadCount()
    } catch (e) {
      // 静默处理
    }
  }
  // 根据链接跳转（映射为小程序路径）
  const miniLink = resolveMiniLink(item.link)
  if (miniLink) {
    uni.navigateTo({
      url: miniLink,
      fail: () => {
        // TabBar页面需要用switchTab
        uni.switchTab({ url: miniLink })
      }
    })
  }
}

// 全部已读
async function handleReadAll() {
  if (!hasUnread.value) return
  try {
    await markAllRead()
    notifications.value.forEach(n => { n.readStatus = 1 })
    appStore.loadUnreadCount()
    uni.showToast({ title: '已全部标记为已读', icon: 'success' })
  } catch (e) {
    uni.showToast({ title: '操作失败', icon: 'none' })
  }
}

// 下拉刷新
onPullDownRefresh(async () => {
  await loadNotifications()
  appStore.loadUnreadCount()
  uni.stopPullDownRefresh()
})
</script>

<style lang="scss" scoped>
.page-container {
  min-height: 100vh;
  background-color: $bg-page;
}

/* ========== 导航栏操作 ========== */
.nav-actions {
  display: flex;
  justify-content: flex-end;
  padding: 8rpx 32rpx;
  background-color: $bg-card;
}

.read-all-btn {
  font-size: 24rpx;
  color: $brand-primary;
  padding: 8rpx 16rpx;

  &--disabled {
    color: $text-muted;
  }
}

/* ========== 加载状态 ========== */
.loading-wrapper {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding-top: 200rpx;
}

.loading-spinner {
  width: 48rpx;
  height: 48rpx;
  border: 4rpx solid $border-color;
  border-top-color: $brand-primary;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
  margin-bottom: 16rpx;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.loading-text {
  font-size: $font-sm;
  color: $text-secondary;
}

/* ========== 消息列表 ========== */
.message-list {
  padding-bottom: 32rpx;
}

.message-group {
  margin-bottom: 8rpx;
}

/* 分组标题 */
.group-title {
  padding: 16rpx 32rpx 8rpx;
}

.group-title__text {
  font-size: 24rpx;
  color: $text-secondary;
}

/* 消息卡片 */
.message-card {
  background-color: $bg-card;
}

/* 消息项 */
.message-item {
  display: flex;
  align-items: center;
  padding: 24rpx 32rpx;
  position: relative;
}

.message-item--unread {
  background-color: rgba(43, 90, 237, 0.02);
}

/* 未读红点 */
.unread-dot {
  position: absolute;
  left: 12rpx;
  top: 50%;
  transform: translateY(-50%);
  width: 12rpx;
  height: 12rpx;
  border-radius: 50%;
  background-color: $color-danger;
}

/* 类型图标 */
.message-icon {
  width: 80rpx;
  height: 80rpx;
  border-radius: 20rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.message-icon__emoji {
  font-size: 36rpx;
}

/* 消息内容 */
.message-content {
  flex: 1;
  margin-left: 20rpx;
  margin-right: 16rpx;
  overflow: hidden;
}

.message-title {
  display: block;
  font-size: 28rpx;
  font-weight: 500;
  color: $text-primary;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.message-desc {
  display: block;
  font-size: 24rpx;
  color: $text-secondary;
  margin-top: 6rpx;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* 消息时间 */
.message-time {
  flex-shrink: 0;
  align-self: flex-start;
  padding-top: 4rpx;
}

.message-time__text {
  font-size: 22rpx;
  color: $text-muted;
}

/* 分隔线 */
.message-divider {
  position: absolute;
  bottom: 0;
  left: 132rpx;
  right: 32rpx;
  height: 1px;
  background-color: $bg-page;
}

/* ========== 空状态 ========== */
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding-top: 300rpx;
}

.empty-icon {
  font-size: 88rpx;
  margin-bottom: 24rpx;
}

.empty-text {
  font-size: 28rpx;
  color: $text-secondary;
}
</style>
