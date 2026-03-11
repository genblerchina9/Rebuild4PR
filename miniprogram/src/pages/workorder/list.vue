<template>
  <view class="wo-list-page">
    <!-- 筛选标签 -->
    <scroll-view scroll-x class="filter-tabs">
      <view
        v-for="tab in filterTabs"
        :key="tab.key"
        class="filter-tab"
        :class="{ active: activeFilter === tab.key }"
        @tap="switchFilter(tab.key)"
      >
        <text>{{ tab.label }}</text>
      </view>
    </scroll-view>

    <!-- 工单列表 -->
    <scroll-view
      scroll-y
      class="wo-scroll"
      :style="{ height: scrollHeight + 'px' }"
      @scrolltolower="loadMore"
      refresher-enabled
      :refresher-triggered="refreshing"
      @refresherrefresh="onRefresh"
    >
      <!-- 空状态 -->
      <view v-if="!loading && list.length === 0" class="page-empty">
        <text class="empty-icon">📋</text>
        <text class="empty-text">暂无工单</text>
      </view>

      <!-- 工单卡片 -->
      <view
        v-for="item in list"
        :key="item.id"
        class="wo-card"
        @tap="goDetail(item.id)"
      >
        <view class="wo-card-header">
          <text class="wo-card-title">{{ item.title }}</text>
          <view class="badge" :class="'badge-' + getStatusType(item.status)">
            <text>{{ getStatusLabel(item.status) }}</text>
          </view>
        </view>
        <view class="wo-card-meta">
          <view class="meta-item">
            <text>📍 {{ item.locationDesc || '未指定' }}</text>
          </view>
          <view class="meta-item">
            <text>{{ getTypeIcon(item.orderType) }} {{ getTypeLabel(item.orderType) }}</text>
          </view>
        </view>
        <view class="wo-card-footer">
          <view class="priority" :class="'priority-' + (item.priority || 'NORMAL').toLowerCase()">
            <view class="priority-dot"></view>
            <text>{{ getPriorityLabel(item.priority) }}</text>
          </view>
          <text class="wo-time">{{ formatRelativeTime(item.createTime) }}</text>
        </view>
      </view>

      <!-- 加载更多 -->
      <view v-if="loading" class="loading-more">
        <text>加载中...</text>
      </view>
      <view v-if="!loading && noMore && list.length > 0" class="loading-more">
        <text>没有更多了</text>
      </view>
    </scroll-view>

    <!-- 浮动新建按钮 -->
    <view class="fab-btn" @tap="goCreate">
      <text class="fab-icon">+</text>
    </view>
  </view>
</template>

<script setup>
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { getMyTodo, getMyCreated, getPool, getMyDone } from '@/api/workOrder'
import { formatRelativeTime } from '@/utils/format'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()

// 当前身份是否是商户
const isMerchant = computed(() => userStore.isMerchant)

// 动态标签：商户身份隐藏"工单池"
const filterTabs = computed(() => {
  const tabs = [
    { key: 'todo', label: '待办' },
    { key: 'created', label: '我创建的' },
    { key: 'done', label: '已完成' }
  ]
  // 商管身份才显示工单池
  if (!isMerchant.value) {
    tabs.splice(2, 0, { key: 'pool', label: '工单池' })
  }
  return tabs
})

// 监听身份切换，重新加载数据
watch(() => userStore.activeIdentity, (newVal, oldVal) => {
  if (newVal !== oldVal) {
    // 重置到待办tab并重新加载
    activeFilter.value = 'todo'
    loadData()
  }
})

// 商户身份默认显示"我创建的"，商管身份默认显示"待办"
const activeFilter = ref(isMerchant.value ? 'created' : 'todo')
const loading = ref(false)
const refreshing = ref(false)
const noMore = ref(false)
const list = ref([])
const scrollHeight = ref(500)

const queryParams = reactive({
  page: 1,
  size: 20
})

// 状态映射（后端返回大写枚举值）
const statusMap = {
  PENDING: { label: '待派单', type: 'primary' },
  PENDING_APPROVAL: { label: '审批中', type: 'warning' },
  POOL: { label: '工单池', type: 'primary' },
  ASSIGNED: { label: '待处理', type: 'warning' },
  PROCESSING: { label: '处理中', type: 'warning' },
  SUSPENDED: { label: '已挂起', type: 'info' },
  COMPLETED: { label: '已完成', type: 'success' },
  VERIFIED: { label: '已验收', type: 'success' },
  CLOSED: { label: '已关闭', type: 'info' },
  CANCELLED: { label: '已取消', type: 'info' }
}

function getStatusLabel(status) {
  return (statusMap[status] || {}).label || status || '未知'
}

function getStatusType(status) {
  return (statusMap[status] || {}).type || 'info'
}

function getTypeIcon(type) {
  const icons = { REPAIR: '🔧', INSPECTION: '🔍', OTHER: '📦' }
  return icons[type] || '📋'
}

function getTypeLabel(type) {
  const labels = { REPAIR: '报修', INSPECTION: '巡检', OTHER: '其他' }
  return labels[type] || type || '其他'
}

function getPriorityLabel(priority) {
  const labels = { URGENT: '特急', HIGH: '紧急', NORMAL: '一般', LOW: '低' }
  return labels[priority] || '一般'
}

// 计算滚动区域高度
onMounted(() => {
  const sysInfo = uni.getSystemInfoSync()
  // filter44 + TabBar安全区域
  const topHeight = sysInfo.statusBarHeight + 44
  const bottomHeight = 50 + (sysInfo.safeAreaInsets ? sysInfo.safeAreaInsets.bottom : 34)
  scrollHeight.value = sysInfo.windowHeight - topHeight - bottomHeight
})

// 每次页面显示时刷新列表（包括创建工单返回后）
onShow(() => {
  loadData()
})

async function loadData() {
  loading.value = true
  queryParams.page = 1
  noMore.value = false
  try {
    const apiFn = activeFilter.value === 'todo'
      ? getMyTodo
      : activeFilter.value === 'created'
        ? getMyCreated
        : activeFilter.value === 'done'
          ? getMyDone
          : getPool
    const res = await apiFn(queryParams)
    const data = res.data
    if (data && data.records) {
      list.value = data.records
      noMore.value = data.records.length < queryParams.size
    } else if (Array.isArray(data)) {
      list.value = data
      noMore.value = true
    } else {
      list.value = []
      noMore.value = true
    }
  } catch (e) {
    list.value = []
  } finally {
    loading.value = false
  }
}

async function loadMore() {
  if (loading.value || noMore.value) return
  queryParams.page++
  loading.value = true
  try {
    const apiFn = activeFilter.value === 'todo'
      ? getMyTodo
      : activeFilter.value === 'created'
        ? getMyCreated
        : activeFilter.value === 'done'
          ? getMyDone
          : getPool
    const res = await apiFn(queryParams)
    const data = res.data
    if (data && data.records) {
      list.value.push(...data.records)
      noMore.value = data.records.length < queryParams.size
    } else {
      noMore.value = true
    }
  } catch (e) {
    queryParams.page--
  } finally {
    loading.value = false
  }
}

async function onRefresh() {
  refreshing.value = true
  await loadData()
  refreshing.value = false
}

function switchFilter(key) {
  activeFilter.value = key
  loadData()
}

function goDetail(id) {
  uni.navigateTo({ url: '/pagesWorkorder/workorder/detail?id=' + id })
}

function goCreate() {
  uni.navigateTo({ url: '/pagesWorkorder/workorder/create' })
}
</script>

<style lang="scss" scoped>
.wo-list-page {
  min-height: 100vh;
  background-color: $bg-page;
  display: flex;
  flex-direction: column;
}

// 筛选标签
.filter-tabs {
  white-space: nowrap;
  padding: 16rpx 32rpx;
  flex-shrink: 0;
}

.filter-tab {
  display: inline-block;
  padding: 12rpx 28rpx;
  border-radius: 40rpx;
  font-size: 26rpx;
  font-weight: 500;
  color: $text-secondary;
  background: $bg-card;
  border: 2rpx solid $border-color;
  margin-right: 16rpx;

  &.active {
    background: $brand-primary;
    color: #fff;
    border-color: $brand-primary;
  }
}

// 滚动区域
.wo-scroll {
  flex: 1;
}

// 工单卡片
.wo-card {
  background: $bg-card;
  border-radius: $radius-md;
  margin: 16rpx 32rpx;
  padding: 28rpx;
  box-shadow: $shadow-card;

  &:active {
    transform: scale(0.985);
  }
}

.wo-card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16rpx;
}

.wo-card-title {
  font-size: 28rpx;
  font-weight: 600;
  color: $text-primary;
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  margin-right: 16rpx;
}

// Badge
.badge {
  display: inline-flex;
  align-items: center;
  padding: 4rpx 16rpx;
  border-radius: 8rpx;
  font-size: 22rpx;
  font-weight: 600;
  flex-shrink: 0;
}

.badge-primary {
  background: #E8EEFF;
  color: $brand-primary;
}

.badge-success {
  background: #E6FFF5;
  color: $color-success;
}

.badge-warning {
  background: #FFF8E6;
  color: #D49800;
}

.badge-danger {
  background: #FFE8EB;
  color: $color-danger;
}

.badge-info {
  background: #F0F2F5;
  color: $color-info;
}

// Meta
.wo-card-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 24rpx;
}

.meta-item {
  font-size: 24rpx;
  color: $text-secondary;
  display: flex;
  align-items: center;
  gap: 8rpx;
}

// Footer
.wo-card-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 20rpx;
  padding-top: 20rpx;
  border-top: 2rpx solid $bg-page;
}

.priority {
  display: flex;
  align-items: center;
  gap: 8rpx;
  font-size: 22rpx;
  font-weight: 600;
}

.priority-dot {
  width: 16rpx;
  height: 16rpx;
  border-radius: 50%;
}

.priority-urgent .priority-dot {
  background: $color-danger;
}
.priority-urgent {
  color: $color-danger;
}

.priority-high .priority-dot {
  background: $color-danger;
}
.priority-high {
  color: $color-danger;
}

.priority-normal .priority-dot {
  background: $color-warning;
}
.priority-normal {
  color: #D49800;
}

.priority-low .priority-dot {
  background: $color-success;
}
.priority-low {
  color: $color-success;
}

.wo-time {
  font-size: 24rpx;
  color: $text-muted;
}

// 浮动按钮
.fab-btn {
  position: fixed;
  right: 40rpx;
  bottom: 200rpx;
  width: 104rpx;
  height: 104rpx;
  background: $brand-primary;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 8px 32px rgba(43, 90, 237, 0.3);
  z-index: 48;

  &:active {
    transform: scale(0.92);
  }
}

.fab-icon {
  font-size: 48rpx;
  color: #fff;
  font-weight: 300;
}

// 空状态
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 120rpx 0;
}

.empty-icon {
  font-size: 80rpx;
  margin-bottom: 16rpx;
}

.empty-text {
  font-size: 28rpx;
  color: $text-muted;
}

// 加载更多
.loading-more {
  text-align: center;
  padding: 24rpx;
  font-size: 24rpx;
  color: $text-muted;
}
</style>
