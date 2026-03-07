<template>
  <view class="renovation-page">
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
      class="renovation-scroll"
      :style="{ height: scrollHeight + 'px' }"
      @scrolltolower="loadMore"
      refresher-enabled
      :refresher-triggered="refreshing"
      @refresherrefresh="onRefresh"
    >
      <!-- 空状态 -->
      <view v-if="!loading && list.length === 0" class="empty-state">
        <text class="empty-icon">&#x1F3D7;</text>
        <text class="empty-text">暂无筹备记录</text>
      </view>

      <!-- 筹备卡片 -->
      <view
        v-for="item in list"
        :key="item.id"
        class="renovation-card"
        @tap="goDetail(item.id)"
      >
        <!-- 头部: 商户 + 状态 -->
        <view class="card-header">
          <view class="shop-info">
            <view class="shop-avatar">
              <text>{{ (item.shopName || item.merchantName || '?').charAt(0) }}</text>
            </view>
            <view class="shop-text">
              <text class="shop-name">{{ item.merchantName || '-' }}</text>
              <text class="shop-location">{{ item.shopName || '-' }}</text>
            </view>
          </view>
          <view class="status-badge" :class="'status-' + getStatusType(item.status)">
            <text>{{ getStatusLabel(item.status) }}</text>
          </view>
        </view>

        <!-- 进度条 -->
        <view class="progress-section">
          <view class="progress-header">
            <text class="progress-label">筹备进度</text>
            <text class="progress-percent">{{ getProgressPercent(item.status) }}%</text>
          </view>
          <view class="progress-bar-bg">
            <view class="progress-bar-fill" :style="{ width: getProgressPercent(item.status) + '%' }"></view>
          </view>
        </view>

        <!-- 信息行 -->
        <view class="card-body">
          <view class="info-row">
            <view class="info-item">
              <text class="info-label">合同编号</text>
              <text class="info-value">{{ item.contractNo || '-' }}</text>
            </view>
            <view class="info-item">
              <text class="info-label">装修类型</text>
              <text class="info-value">{{ getRenovationTypeLabel(item.renovationType) }}</text>
            </view>
          </view>
          <view class="info-row">
            <view class="info-item">
              <text class="info-label">申请日期</text>
              <text class="info-value">{{ formatDate(item.applyDate) }}</text>
            </view>
            <view class="info-item">
              <text class="info-label">计划完工</text>
              <text class="info-value">{{ formatDate(item.plannedEndDate) }}</text>
            </view>
          </view>
        </view>

        <!-- 底部 -->
        <view class="card-footer">
          <view class="step-dots">
            <view v-for="(step, idx) in steps" :key="idx"
              class="step-dot" :class="{ done: idx < getStepIndex(item.status), current: idx === getStepIndex(item.status) }">
            </view>
          </view>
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
import { getRenovationPage } from '../api/renovation'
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
  pageNum: 1,
  pageSize: 20,
  status: ''
})

var statusTabs = [
  { key: '', label: '全部' },
  { key: 'PENDING_ENTRY', label: '待进场' },
  { key: 'PENDING_REVIEW', label: '待审图' },
  { key: 'RENOVATING', label: '装修中' },
  { key: 'PENDING_OPENING', label: '待开业' },
  { key: 'OPENED', label: '已开业' }
]

var statusMap = {
  PENDING_ENTRY: { label: '待进场', type: 'warning' },
  PENDING_REVIEW: { label: '待审图', type: 'info' },
  REVIEW_APPROVED: { label: '审图通过', type: 'primary' },
  REVIEW_REJECTED: { label: '审图驳回', type: 'danger' },
  RENOVATING: { label: '装修中', type: 'primary' },
  PENDING_OPENING: { label: '待开业', type: 'success' },
  OPENED: { label: '已开业', type: 'success' }
}

var steps = ['待进场', '审图', '装修中', '待开业', '已开业']

function getStatusLabel(s) { return (statusMap[s] || {}).label || s || '未知' }
function getStatusType(s) { return (statusMap[s] || {}).type || 'info' }

function getRenovationTypeLabel(type) {
  var map = { STANDARD: '标准装修', SIMPLE: '简装', MAJOR: '大型装修' }
  return map[type] || type || '-'
}

function getProgressPercent(status) {
  var map = { PENDING_ENTRY: 10, PENDING_REVIEW: 20, REVIEW_APPROVED: 30, REVIEW_REJECTED: 20, RENOVATING: 50, PENDING_OPENING: 80, OPENED: 100 }
  return map[status] || 0
}

function getStepIndex(status) {
  var map = { PENDING_ENTRY: 0, PENDING_REVIEW: 1, REVIEW_APPROVED: 1, REVIEW_REJECTED: 1, RENOVATING: 2, PENDING_OPENING: 3, OPENED: 4 }
  return map[status] != null ? map[status] : -1
}

onMounted(function() {
  var sysInfo = uni.getSystemInfoSync()
  scrollHeight.value = sysInfo.windowHeight - 88
  loadData()
})

async function loadData() {
  loading.value = true
  queryParams.pageNum = 1
  queryParams.status = activeStatus.value
  noMore.value = false
  // 商户身份：只查询当前商户的装修记录
  if (userStore.isMerchant && userStore.currentMerchant) {
    queryParams.merchantId = userStore.currentMerchant.merchantId
  } else {
    delete queryParams.merchantId
  }
  try {
    var res = await getRenovationPage(queryParams)
    var data = res.data
    if (data && data.records) {
      list.value = data.records
      noMore.value = data.records.length < queryParams.pageSize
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
  queryParams.pageNum++
  loading.value = true
  try {
    var res = await getRenovationPage(queryParams)
    var data = res.data
    if (data && data.records) {
      list.value = list.value.concat(data.records)
      noMore.value = data.records.length < queryParams.pageSize
    } else {
      noMore.value = true
    }
  } catch (e) {
    queryParams.pageNum--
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
  uni.navigateTo({ url: '/pagesBusiness/renovation/detail?id=' + id })
}

</script>

<style lang="scss" scoped>
.renovation-page {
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

.renovation-scroll { flex: 1; padding-bottom: 32rpx; }

.renovation-card {
  background: $bg-card; border-radius: $radius-md;
  margin: 16rpx 32rpx; padding: 28rpx; box-shadow: $shadow-card;
  &:active { transform: scale(0.985); }
}

.card-header {
  display: flex; align-items: center; justify-content: space-between; margin-bottom: 20rpx;
}

.shop-info { display: flex; align-items: center; gap: 16rpx; flex: 1; min-width: 0; }

.shop-avatar {
  width: 72rpx; height: 72rpx; border-radius: 18rpx;
  background: linear-gradient(135deg, #00C48C, #00E6A0);
  display: flex; align-items: center; justify-content: center;
  flex-shrink: 0; font-size: 32rpx; font-weight: 600; color: #fff;
}

.shop-text { flex: 1; min-width: 0; }

.shop-name {
  display: block; font-size: 28rpx; font-weight: 600; color: $text-primary;
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}

.shop-location { display: block; font-size: 22rpx; color: $text-muted; margin-top: 4rpx; }

.status-badge {
  display: inline-flex; align-items: center; padding: 6rpx 16rpx;
  border-radius: 8rpx; font-size: 22rpx; font-weight: 600; flex-shrink: 0;
}

.status-success { background: #E6FFF5; color: $color-success; }
.status-primary { background: #E8EEFF; color: $brand-primary; }
.status-warning { background: #FFF8E6; color: #D49800; }
.status-info { background: #F0F2F5; color: $color-info; }

.progress-section { margin-bottom: 16rpx; }

.progress-header {
  display: flex; justify-content: space-between; margin-bottom: 8rpx;
}

.progress-label { font-size: 22rpx; color: $text-muted; }
.progress-percent { font-size: 22rpx; color: $brand-primary; font-weight: 600; }

.progress-bar-bg {
  height: 12rpx; background: $bg-page; border-radius: 6rpx; overflow: hidden;
}

.progress-bar-fill {
  height: 100%; border-radius: 6rpx;
  background: linear-gradient(90deg, $brand-primary, $brand-primary-light);
  transition: width 0.3s;
}

.card-body { margin-bottom: 16rpx; }

.info-row { display: flex; gap: 24rpx; margin-bottom: 8rpx; }

.info-item { flex: 1; }

.info-label { font-size: 22rpx; color: $text-muted; display: block; }
.info-value { font-size: 24rpx; color: $text-primary; font-weight: 500; display: block; margin-top: 4rpx; }

.card-footer {
  display: flex; align-items: center; justify-content: space-between;
  padding-top: 16rpx; border-top: 2rpx solid $bg-page;
}

.step-dots { display: flex; align-items: center; gap: 12rpx; }

.step-dot {
  width: 16rpx; height: 16rpx; border-radius: 50%;
  background: $border-color;
  &.done { background: $color-success; }
  &.current { background: $brand-primary; width: 24rpx; border-radius: 8rpx; }
}

.card-arrow { font-size: 32rpx; color: $text-muted; }

.empty-state {
  display: flex; flex-direction: column; align-items: center;
  justify-content: center; padding: 120rpx 0;
}
.empty-icon { font-size: 80rpx; margin-bottom: 16rpx; }
.empty-text { font-size: 28rpx; color: $text-muted; }

.loading-more { text-align: center; padding: 24rpx; font-size: 24rpx; color: $text-muted; }
</style>
