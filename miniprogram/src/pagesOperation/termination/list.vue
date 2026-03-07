<template>
  <view class="termination-page">
    <!-- 状态筛选 -->
    <scroll-view scroll-x class="filter-tabs">
      <view
        v-for="tab in statusTabs"
        :key="tab.key"
        class="filter-tab"
        :class="{ active: activeStatus === tab.key }"
        @tap="switchStatus(tab.key)"
      >
        <text>{{ tab.label }}</text>
      </view>
    </scroll-view>

    <!-- 列表 -->
    <scroll-view
      scroll-y
      class="list-scroll"
      :style="{ height: scrollHeight + 'px' }"
      @scrolltolower="loadMore"
      refresher-enabled
      :refresher-triggered="refreshing"
      @refresherrefresh="onRefresh"
    >
      <!-- 空状态 -->
      <view v-if="!loading && list.length === 0" class="empty-state">
        <text class="empty-icon">&#x1F6AA;</text>
        <text class="empty-text">暂无退场记录</text>
      </view>

      <!-- 退场卡片 -->
      <view
        v-for="item in list"
        :key="item.id"
        class="card"
        @tap="goDetail(item.id)"
      >
        <!-- 头部: 退场编号 + 状态 -->
        <view class="card-header">
          <view class="card-title-wrap">
            <text class="card-title">{{ item.terminationNo || '-' }}</text>
            <text class="card-sub">{{ item.merchantName || '-' }}</text>
          </view>
          <view class="status-badge" :class="'status-' + getStatusType(item.status)">
            <text>{{ getStatusLabel(item.status) }}</text>
          </view>
        </view>

        <!-- 信息行 -->
        <view class="card-body">
          <view class="info-row">
            <view class="info-item">
              <text class="info-label">铺位</text>
              <text class="info-value">{{ item.shopName || '-' }}</text>
            </view>
            <view class="info-item">
              <text class="info-label">退场类型</text>
              <text class="info-value">{{ getTypeLabel(item.terminationType) }}</text>
            </view>
          </view>
          <view class="info-row">
            <view class="info-item">
              <text class="info-label">退场日期</text>
              <text class="info-value">{{ formatDate(item.exitDate) }}</text>
            </view>
            <view class="info-item">
              <text class="info-label">合同编号</text>
              <text class="info-value">{{ item.contractNo || '-' }}</text>
            </view>
          </view>
        </view>

        <!-- 底部：进度指示 -->
        <view class="card-footer">
          <view class="step-dots">
            <view v-for="(step, idx) in steps" :key="idx"
              class="step-dot"
              :class="{ done: idx < getStepIndex(item), current: idx === getStepIndex(item) }">
            </view>
          </view>
          <text class="step-label">{{ getStepLabel(item) }}</text>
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
import { getTerminationList } from '../api/termination'
import { useUserStore } from '@/stores/user'
import { formatDate } from '@/utils/format'

const userStore = useUserStore()

var activeStatus = ref('')
var loading = ref(false)
var refreshing = ref(false)
var noMore = ref(false)
var list = ref([])
var scrollHeight = ref(500)

var queryParams = reactive({
  page: 1,
  size: 20,
  status: ''
})

var statusTabs = [
  { key: '', label: '全部' },
  { key: 'DRAFT', label: '草稿' },
  { key: 'PENDING', label: '审批中' },
  { key: 'COMPLETED', label: '已完成' },
  { key: 'CANCELLED', label: '已取消' }
]

var statusMap = {
  DRAFT: { label: '草稿', type: 'info' },
  PENDING: { label: '审批中', type: 'warning' },
  TERMINATING: { label: '退场中', type: 'primary' },
  COMPLETED: { label: '已完成', type: 'success' },
  CANCELLED: { label: '已取消', type: 'danger' }
}

var steps = ['提交', '招商确认', '财务结算', '运营交还', '完成']

function getStatusLabel(s) { return (statusMap[s] || {}).label || s || '未知' }
function getStatusType(s) { return (statusMap[s] || {}).type || 'info' }

function getTypeLabel(type) {
  var map = { NORMAL_EXPIRY: '合同到期', EARLY_TERMINATION: '提前退场', BREACH: '违约退场' }
  return map[type] || type || '-'
}

function getStepIndex(item) {
  var s = item.status
  if (s === 'DRAFT') return 0
  if (s === 'PENDING' || s === 'TERMINATING') return 1
  if (s === 'COMPLETED') return 4
  if (s === 'CANCELLED') return -1
  return 0
}

function getStepLabel(item) {
  var s = item.status
  if (s === 'DRAFT') return '待提交'
  if (s === 'PENDING') return '审批中'
  if (s === 'TERMINATING') return '退场中'
  if (s === 'COMPLETED') return '已完成'
  if (s === 'CANCELLED') return '已取消'
  return ''
}

onMounted(function() {
  var sysInfo = uni.getSystemInfoSync()
  scrollHeight.value = sysInfo.windowHeight - 88
  loadData()
})

async function loadData() {
  loading.value = true
  queryParams.page = 1
  queryParams.status = activeStatus.value
  noMore.value = false
  // 商户身份：只查询当前商户的退场记录
  if (userStore.isMerchant && userStore.currentMerchant) {
    queryParams.merchantId = userStore.currentMerchant.merchantId
  } else {
    delete queryParams.merchantId
  }
  try {
    var res = await getTerminationList(queryParams)
    var data = res.data
    if (data && data.records) {
      list.value = data.records
      noMore.value = data.records.length < queryParams.size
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
    var res = await getTerminationList(queryParams)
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

function switchStatus(key) {
  activeStatus.value = key
  loadData()
}

function goDetail(id) {
  uni.navigateTo({ url: '/pagesOperation/termination/detail?id=' + id })
}
</script>

<style lang="scss" scoped>
.termination-page {
  min-height: 100vh;
  background-color: $bg-page;
  display: flex;
  flex-direction: column;
}

.filter-tabs {
  white-space: nowrap; padding: 16rpx 32rpx; background: $bg-card; flex-shrink: 0;
}

.filter-tab {
  display: inline-block; padding: 12rpx 28rpx; border-radius: 40rpx;
  font-size: 26rpx; font-weight: 500; color: $text-secondary;
  background: $bg-page; border: 2rpx solid $border-color; margin-right: 16rpx;
  &.active { background: $brand-primary; color: #fff; border-color: $brand-primary; }
}

.list-scroll { flex: 1; padding-bottom: 32rpx; }

.card {
  background: $bg-card; border-radius: $radius-md;
  margin: 16rpx 32rpx; padding: 28rpx; box-shadow: $shadow-card;
  &:active { transform: scale(0.985); }
}

.card-header {
  display: flex; align-items: flex-start; justify-content: space-between; margin-bottom: 20rpx;
}

.card-title-wrap { flex: 1; min-width: 0; }

.card-title {
  display: block; font-size: 28rpx; font-weight: 600; color: $text-primary;
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}

.card-sub { display: block; font-size: 22rpx; color: $text-muted; margin-top: 4rpx; }

.status-badge {
  display: inline-flex; align-items: center; padding: 6rpx 16rpx;
  border-radius: 8rpx; font-size: 22rpx; font-weight: 600; flex-shrink: 0; margin-left: 16rpx;
}
.status-success { background: #E6FFF5; color: $color-success; }
.status-primary { background: #E8EEFF; color: $brand-primary; }
.status-warning { background: #FFF8E6; color: #D49800; }
.status-info { background: #F0F2F5; color: $color-info; }
.status-danger { background: #FFF0F0; color: $color-danger; }

.card-body { margin-bottom: 16rpx; }
.info-row { display: flex; gap: 24rpx; margin-bottom: 8rpx; }
.info-item { flex: 1; }
.info-label { font-size: 22rpx; color: $text-muted; display: block; }
.info-value { font-size: 24rpx; color: $text-primary; font-weight: 500; display: block; margin-top: 4rpx; }

.card-footer {
  display: flex; align-items: center; padding-top: 16rpx; border-top: 2rpx solid $bg-page;
}
.step-dots { display: flex; align-items: center; gap: 8rpx; }
.step-dot {
  width: 12rpx; height: 12rpx; border-radius: 50%; background: $border-color;
  &.done { background: $color-success; }
  &.current { background: $brand-primary; width: 20rpx; border-radius: 6rpx; }
}
.step-label { flex: 1; font-size: 22rpx; color: $text-muted; margin-left: 12rpx; }
.card-arrow { font-size: 32rpx; color: $text-muted; }

.empty-state {
  display: flex; flex-direction: column; align-items: center;
  justify-content: center; padding: 120rpx 0;
}
.empty-icon { font-size: 80rpx; margin-bottom: 16rpx; }
.empty-text { font-size: 28rpx; color: $text-muted; }

.loading-more { text-align: center; padding: 24rpx; font-size: 24rpx; color: $text-muted; }
</style>
