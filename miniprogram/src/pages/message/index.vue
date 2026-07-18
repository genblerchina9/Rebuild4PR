<template>
  <view class="page-container">
    <!-- ========== 蓝渐变头部 ========== -->
    <view class="grad-head" :style="{ paddingTop: (statusBarPx + 12) + 'px' }">
      <view class="decor"></view>
      <view class="head-row">
        <view class="g-title">消息中心</view>
        <text
          class="read-all-btn"
          :class="{ 'read-all-btn--disabled': !hasUnread }"
          @tap="handleReadAll"
        >全部已读</text>
      </view>
    </view>

    <!-- 加载状态 -->
    <view v-if="loading" class="page-loading">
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

        <!-- 消息卡列表 -->
        <view class="message-card">
          <view
            v-for="(item, idx) in items"
            :key="item.id"
            class="message-item"
            @tap="handleRead(item)"
          >
            <!-- 类型图标 -->
            <view class="message-icon" :style="{ background: getTypeStyle(item.type).bgColor }">
              <AppIcon :name="getTypeStyle(item.type).icon" color="#1C1C1E" :size="36" />
            </view>

            <!-- 内容 -->
            <view class="message-content">
              <view class="title-row">
                <text class="message-title">{{ item.title }}</text>
                <!-- 未读红点 -->
                <view v-if="item.readStatus === 0" class="unread-dot"></view>
              </view>
              <text class="message-desc">{{ item.content }}</text>
            </view>

            <!-- 时间 -->
            <view class="message-time">
              <text class="message-time__text">{{ formatMessageTime(item.createTime) }}</text>
            </view>
          </view>
        </view>
      </view>

      <view class="bottom-spacer"></view>
    </scroll-view>

    <!-- 空状态 -->
    <view v-else class="page-empty">
      <AppIcon name="emptyNews" color="#C7C7CC" :size="80" />
      <text class="empty-text">暂无消息</text>
    </view>
  </view>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { onPullDownRefresh, onShow } from '@dcloudio/uni-app'
import { useAppStore } from '../../stores/app'
import { useUserStore } from '../../stores/user'
import { getNotifications, markAsRead, markAllRead } from '../../api/notification'
import { getTodoTaskIdByBusiness } from '../../api/task'
import { formatDate } from '../../utils/format'
import { safeNavigate } from '../../utils/navigate'

const appStore = useAppStore()
const userStore = useUserStore()

// 商户角色允许查看的通知类型
const MERCHANT_ALLOWED_BIZ_TYPES = ['WORK_ORDER', 'BILLING', 'RENOVATION']

const statusBarPx = ref(0)
const notifications = ref([])
const loading = ref(false)
const scrollHeight = ref(0)

function onWsNotification() {
  loadNotifications()
}

onMounted(() => {
  const windowInfo = uni.getWindowInfo ? uni.getWindowInfo() : uni.getSystemInfoSync()
  statusBarPx.value = windowInfo.statusBarHeight || 0
  // 头部(状态栏+标题区约96px) + tabBar(50+安全区)
  const headH = statusBarPx.value + 96
  const bottomH = 50 + (windowInfo.safeAreaInsets ? windowInfo.safeAreaInsets.bottom : 34)
  scrollHeight.value = windowInfo.windowHeight - headH - bottomH

  loadNotifications()
  // 监听 WebSocket 推送，自动刷新列表
  uni.$on('ws:notification', onWsNotification)
})

onUnmounted(() => {
  uni.$off('ws:notification', onWsNotification)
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
    'APPROVAL': { icon: 'approval', iconColor: '#34C759', bgColor: '#EAFBEF' },
    'BUSINESS': { icon: 'message', iconColor: '#2563EB', bgColor: '#EBF3FF' },
    'SYSTEM': { icon: 'alert-circle', iconColor: '#F5483B', bgColor: '#FFEEEE' },
  }
  // 按关键字匹配
  if (!type) return map['BUSINESS']
  const upper = type.toUpperCase()
  if (upper.includes('APPROV') || upper.includes('TASK')) return map['APPROVAL']
  if (upper.includes('OVERDUE') || upper.includes('EXPIR')) return map['SYSTEM']
  if (upper.includes('RENOVATION') || upper.includes('OPEN')) {
    return { icon: 'renovation', iconColor: '#FA8C16', bgColor: '#FFF1E0' }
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
function resolveMiniLink(item) {
  const link = item.link || ''
  const bizType = item.bizType || ''
  const bizId = item.bizId || ''

  // 提取 query 参数中的 id
  const idMatch = link.match(/[?&]id=([^&]+)/)
  const queryId = idMatch ? idMatch[1] : ''

  // 提取 RESTful 路径中的 id (如 /bill/detail/123)
  const restfulMatch = link.match(/\/(\w+)\/detail\/(\d+)/)
  const restfulId = restfulMatch ? restfulMatch[2] : ''

  // 优先使用 bizId
  const targetId = bizId || queryId || restfulId

  // 审批任务：直接跳转到审批列表页（详情页需要 taskId，由 handleRead 特殊处理）
  if (link.includes('workflow/todo') || link.includes('workflow/done') || bizType === 'TASK') {
    return '/pagesApproval/approval/list'
  }

  // Web路由 → 小程序路径映射
  // 账单详情：直接跳转到账单详情页
  if (link.includes('/bill/detail/') || link.includes('/billing') || bizType === 'BILLING') {
    if (targetId) {
      return '/pagesBusiness/finance/payment?id=' + targetId
    }
    return '/pagesBusiness/finance/overview'
  }

  // 工单：直接跳转到工单详情页
  if ((link.includes('workorder') || link.includes('work-order')) && targetId) {
    return '/pagesWorkorder/workorder/detail?id=' + targetId
  }
  if (link.includes('workorder') || link.includes('work-order')) {
    return '/pages/workorder/list'
  }

  // 合同
  if (link.includes('/contract') && targetId) {
    return '/pagesBusiness/contract/list'
  }

  // 意向
  if (link.includes('/intention') && targetId) {
    return '/pagesBusiness/intention/detail?id=' + targetId
  }

  // 开业筹备/装修
  if (link.includes('/renovation') && targetId) {
    return '/pagesBusiness/renovation/detail?id=' + targetId
  }
  if (bizType === 'RENOVATION' && targetId) {
    return '/pagesBusiness/renovation/detail?id=' + targetId
  }

  // 无法映射的链接不跳转
  return ''
}

// 检测是否是审批任务通知
function isApprovalTaskNotification(item) {
  const title = item.title || ''
  // 标题包含"待办"关键字，且不是单纯的业务通知
  return title.includes('待办') || title.includes('审批')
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

  // 特殊处理：审批任务通知
  if (isApprovalTaskNotification(item) && item.bizType && item.bizId) {
    try {
      const res = await getTodoTaskIdByBusiness(item.bizType, item.bizId)
      const taskId = res.data
      if (taskId) {
        uni.navigateTo({
          url: '/pagesApproval/approval/detail?id=' + taskId
        })
        return
      }
    } catch (e) {
      // API 失败，降级到普通跳转
      console.log('获取待办任务ID失败，使用默认跳转')
    }
  }

  // 根据链接跳转（映射为小程序路径）
  const miniLink = resolveMiniLink(item)
  if (miniLink) {
    safeNavigate(miniLink)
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
  background: #F4F6FB;
}

/* ========== 蓝渐变头部 ========== */
.grad-head {
  position: relative;
  background: linear-gradient(160deg, #5B8DEF 0%, #3B6FE0 55%, #2F5BC9 100%);
  padding: 16rpx 36rpx 40rpx;
  border-radius: 0 0 52rpx 52rpx;
  overflow: hidden;
}
.decor {
  position: absolute;
  top: -120rpx; right: -80rpx;
  width: 320rpx; height: 320rpx;
  background: radial-gradient(circle, rgba(255,255,255,0.16), transparent 70%);
  border-radius: 50%;
}
.head-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  position: relative;
  z-index: 2;
}
.g-title {
  font-size: 42rpx;
  font-weight: 800;
  color: #fff;
}
.read-all-btn {
  font-size: 26rpx;
  color: #fff;
  padding: 10rpx 24rpx;
  background: rgba(255,255,255,0.22);
  border-radius: 32rpx;
  font-weight: 500;
}
.read-all-btn--disabled {
  opacity: 0.5;
}

/* ========== 加载/空状态 ========== */
.page-loading {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 120rpx 0;
}
.loading-spinner {
  width: 56rpx; height: 56rpx;
  border: 4rpx solid #E5E8EE;
  border-top-color: #3B6FE0;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}
@keyframes spin {
  to { transform: rotate(360deg); }
}
.loading-text {
  font-size: 26rpx;
  color: #9AA3B2;
  margin-top: 20rpx;
}

.page-empty {
  text-align: center;
  padding: 160rpx 0;
  display: flex;
  flex-direction: column;
  align-items: center;
}
.empty-text {
  display: block;
  font-size: 28rpx;
  color: #9AA3B2;
  margin-top: 20rpx;
}

/* ========== 消息列表 ========== */
.message-list {
  padding: 8rpx 0 32rpx;
}
.message-group {
  margin-bottom: 8rpx;
}

/* 分组标题 */
.group-title {
  padding: 24rpx 36rpx 12rpx;
}
.group-title__text {
  font-size: 24rpx;
  color: #9AA3B2;
  font-weight: 500;
}

/* 消息卡片 */
.message-card {
  background: #fff;
  border-radius: 32rpx;
  margin: 0 28rpx;
  padding: 8rpx 32rpx;
  box-shadow: 0 8rpx 28rpx rgba(28,34,48,0.05);
}

/* 消息项 */
.message-item {
  display: flex;
  align-items: flex-start;
  gap: 20rpx;
  padding: 26rpx 0;
  border-bottom: 1rpx solid #F2F4F8;
}
.message-item:last-child {
  border-bottom: none;
}

/* 类型图标 */
.message-icon {
  width: 80rpx; height: 80rpx;
  border-radius: 22rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}
/* 消息内容 */
.message-content {
  flex: 1;
  min-width: 0;
}
.title-row {
  display: flex;
  align-items: center;
  gap: 10rpx;
}
.message-title {
  font-size: 28rpx;
  font-weight: 600;
  color: #1A1F36;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  flex: 1;
}
.message-desc {
  display: block;
  font-size: 24rpx;
  color: #9AA3B2;
  margin-top: 8rpx;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* 未读红点 */
.unread-dot {
  width: 14rpx; height: 14rpx;
  border-radius: 50%;
  background: #F5483B;
  flex-shrink: 0;
}

/* 消息时间 */
.message-time {
  flex-shrink: 0;
  padding-top: 4rpx;
}
.message-time__text {
  font-size: 22rpx;
  color: #B8BFCC;
}

.bottom-spacer {
  height: 40rpx;
}
</style>
