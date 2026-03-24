<template>
  <view class="approval-page">
    <!-- Tab 切换 -->
    <view class="tab-bar">
      <view
        class="tab-item"
        :class="{ active: activeTab === 'todo' }"
        @tap="switchTab('todo')"
      >
        <text>待审批</text>
        <view v-if="todoCount > 0" class="tab-badge">
          <text>{{ todoCount > 99 ? '99+' : todoCount }}</text>
        </view>
      </view>
      <view
        class="tab-item"
        :class="{ active: activeTab === 'done' }"
        @tap="switchTab('done')"
      >
        <text>已审批</text>
      </view>
    </view>

    <!-- 列表 -->
    <scroll-view
      scroll-y
      class="approval-scroll"
      :style="{ height: scrollHeight + 'px' }"
      @scrolltolower="loadMore"
      refresher-enabled
      :refresher-triggered="refreshing"
      @refresherrefresh="onRefresh"
    >
      <!-- 空状态 -->
      <view v-if="!loading && list.length === 0" class="page-empty">
        <text class="empty-icon">&#x1F4CB;</text>
        <text class="empty-text">{{ activeTab === 'todo' ? '暂无待审批事项' : '暂无审批记录' }}</text>
      </view>

      <!-- 审批卡片列表 -->
      <view
        v-for="item in list"
        :key="item.id"
        class="approval-card"
        @tap="goDetail(item.id)"
      >
        <!-- 业务类型标签 + 状态 -->
        <view class="card-header">
          <view class="biz-type-tag" :style="{ backgroundColor: getBizTypeColor(item.businessType) }">
            <text>{{ getBizTypeLabel(item.businessType) }}</text>
          </view>
          <view class="status-badge" :class="'status-' + getActionType(item)">
            <text>{{ getActionLabel(item) }}</text>
          </view>
        </view>

        <!-- 标题 -->
        <text class="card-title">{{ item.businessTitle || item.taskName || '审批任务' }}</text>

        <!-- 信息行 -->
        <view class="card-meta">
          <view class="meta-row">
            <text class="meta-label">流程编号</text>
            <text class="meta-value meta-value--id">{{ item.processInstanceId || '-' }}</text>
          </view>
          <view class="meta-row">
            <text class="meta-label">申请人</text>
            <text class="meta-value">{{ item.assigneeName || '-' }}</text>
          </view>
          <view class="meta-row">
            <text class="meta-label">{{ activeTab === 'todo' ? '接收时间' : '处理时间' }}</text>
            <text class="meta-value">{{ formatRelativeTime(activeTab === 'todo' ? item.receiveTime : item.completeTime) }}</text>
          </view>
        </view>

        <!-- 底部操作提示 -->
        <view v-if="activeTab === 'todo'" class="card-footer">
          <text class="card-footer-hint">点击查看详情并处理</text>
          <text class="card-arrow">&#x203A;</text>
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
  </view>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { getTodoTasks, getDoneTasks } from '../api/task'
import { formatRelativeTime } from '@/utils/format'

const activeTab = ref('todo')
const loading = ref(false)
const refreshing = ref(false)
const noMore = ref(false)
const list = ref([])
const todoCount = ref(0)
const scrollHeight = ref(500)

const queryParams = reactive({
  page: 1,
  size: 20
})

// 业务类型映射
var bizTypeMap = {
  CONTRACT: { label: '合同', color: '#E8EEFF' },
  BILLING: { label: '账单', color: '#FFF8E6' },
  RENOVATION: { label: '筹备', color: '#E6FFF5' },
  INTENTION: { label: '意向', color: '#FFE8EB' },
  TERMINATION: { label: '终止', color: '#F0F2F5' },
  WORK_ORDER: { label: '工单', color: '#E8F4FF' }
}

function getBizTypeLabel(type) {
  return (bizTypeMap[type] || {}).label || type || '其他'
}

function getBizTypeColor(type) {
  return (bizTypeMap[type] || {}).color || '#F0F2F5'
}

function getActionLabel(item) {
  if (item.taskStatus === 'PENDING') return '待处理'
  if (item.action === 'APPROVE') return '已通过'
  if (item.action === 'REJECT') return '已驳回'
  if (item.action === 'TRANSFER') return '已转办'
  if (item.taskStatus === 'COMPLETED') return '已处理'
  return item.taskStatus || '待处理'
}

function getActionType(item) {
  if (item.taskStatus === 'PENDING') return 'warning'
  if (item.action === 'APPROVE') return 'success'
  if (item.action === 'REJECT') return 'danger'
  return 'info'
}

onMounted(function() {
  var sysInfo = uni.getSystemInfoSync()
  var statusBarH = sysInfo.statusBarHeight || 0
  // 导航栏88rpx≈44px + tab栏88rpx≈44px + TabBar(如果来自TabBar页面)
  scrollHeight.value = sysInfo.windowHeight - 44
  loadData()
})

async function loadData() {
  loading.value = true
  queryParams.page = 1
  noMore.value = false
  try {
    var apiFn = activeTab.value === 'todo' ? getTodoTasks : getDoneTasks
    var res = await apiFn(queryParams)
    var data = res.data
    if (data && data.records) {
      list.value = data.records
      noMore.value = data.records.length < queryParams.size
      if (activeTab.value === 'todo') {
        todoCount.value = data.total || 0
      }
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
    var apiFn = activeTab.value === 'todo' ? getTodoTasks : getDoneTasks
    var res = await apiFn(queryParams)
    var data = res.data
    if (data && data.records) {
      list.value = list.value.concat(data.records)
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

function switchTab(tab) {
  activeTab.value = tab
  loadData()
}

function goDetail(id) {
  uni.navigateTo({ url: '/pagesApproval/approval/detail?id=' + id })
}

</script>

<style lang="scss" scoped>
.approval-page {
  min-height: 100vh;
  background-color: $bg-page;
  display: flex;
  flex-direction: column;
}

// Tab切换
.tab-bar {
  display: flex;
  background: $bg-card;
  border-bottom: 2rpx solid $bg-page;
  flex-shrink: 0;
}

.tab-item {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24rpx 0;
  font-size: 28rpx;
  font-weight: 500;
  color: $text-secondary;
  position: relative;

  &.active {
    color: $brand-primary;
    font-weight: 600;

    &::after {
      content: '';
      position: absolute;
      bottom: 0;
      left: 30%;
      right: 30%;
      height: 6rpx;
      background: $brand-primary;
      border-radius: 3rpx;
    }
  }
}

.tab-badge {
  position: absolute;
  top: 12rpx;
  right: 25%;
  min-width: 32rpx;
  height: 32rpx;
  padding: 0 8rpx;
  border-radius: 16rpx;
  background: $color-danger;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20rpx;
  color: #fff;
  font-weight: 600;
}

// 滚动区域
.approval-scroll {
  flex: 1;
  padding-bottom: 32rpx;
}

// 审批卡片
.approval-card {
  background: $bg-card;
  border-radius: $radius-md;
  margin: 16rpx 32rpx;
  padding: 28rpx;
  box-shadow: $shadow-card;

  &:active {
    transform: scale(0.985);
  }
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16rpx;
}

.biz-type-tag {
  display: inline-flex;
  align-items: center;
  padding: 6rpx 16rpx;
  border-radius: 8rpx;
  font-size: 22rpx;
  font-weight: 600;
  color: $text-primary;
}

.status-badge {
  display: inline-flex;
  align-items: center;
  padding: 4rpx 16rpx;
  border-radius: 8rpx;
  font-size: 22rpx;
  font-weight: 600;
}

.status-warning {
  background: #FFF8E6;
  color: #D49800;
}

.status-success {
  background: #E6FFF5;
  color: $color-success;
}

.status-danger {
  background: #FFE8EB;
  color: $color-danger;
}

.status-info {
  background: #F0F2F5;
  color: $color-info;
}

.card-title {
  display: block;
  font-size: 28rpx;
  font-weight: 600;
  color: $text-primary;
  margin-bottom: 16rpx;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.card-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 16rpx;
}

.meta-row {
  display: flex;
  align-items: center;
  gap: 8rpx;
  font-size: 24rpx;
}

.meta-label {
  color: $text-muted;
}

.meta-value {
  color: $text-secondary;

  &--id {
    font-family: monospace;
    font-size: 20rpx;
    color: $text-muted;
  }
}

.card-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 20rpx;
  padding-top: 20rpx;
  border-top: 2rpx solid $bg-page;
}

.card-footer-hint {
  font-size: 24rpx;
  color: $brand-primary;
}

.card-arrow {
  font-size: 32rpx;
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
