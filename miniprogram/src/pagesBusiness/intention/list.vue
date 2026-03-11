<template>
  <view class="intention-page">
    <!-- 搜索栏 -->
    <view class="search-bar">
      <view class="search-input-wrap">
        <text class="search-icon">&#x1F50D;</text>
        <input
          class="search-input"
          type="text"
          placeholder="搜索品牌/商户"
          v-model="keyword"
          @confirm="doSearch"
          @input="onSearchInput"
        />
        <text v-if="keyword" class="search-clear" @tap="clearSearch">&#x2715;</text>
      </view>
    </view>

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
      class="intention-scroll"
      :style="{ height: scrollHeight + 'px' }"
      @scrolltolower="loadMore"
      refresher-enabled
      :refresher-triggered="refreshing"
      @refresherrefresh="onRefresh"
    >
      <!-- 空状态 -->
      <view v-if="!loading && list.length === 0" class="page-empty">
        <text class="empty-icon">&#x1F4CB;</text>
        <text class="empty-text">暂无意向记录</text>
      </view>

      <!-- 意向卡片 -->
      <view
        v-for="item in list"
        :key="item.id"
        class="intention-card"
        @tap="goDetail(item.id)"
      >
        <!-- 头部: 品牌名 + 状态 -->
        <view class="card-header">
          <view class="brand-info">
            <view class="brand-avatar">
              <text>{{ (item.brandName || '?').charAt(0) }}</text>
            </view>
            <view class="brand-text">
              <text class="brand-name">{{ item.brandName || '未知品牌' }}</text>
              <text class="intention-no">{{ item.intentionNo || '' }}</text>
            </view>
          </view>
          <view class="status-badge" :class="'status-' + getStatusType(item.intentionStatus)">
            <text>{{ getStatusLabel(item.intentionStatus) }}</text>
          </view>
        </view>

        <!-- 信息 -->
        <view class="card-body">
          <view class="info-item">
            <text class="info-icon">&#x1F3E2;</text>
            <text class="info-text">{{ item.merchantName || '-' }}</text>
          </view>
          <view class="info-item">
            <text class="info-icon">&#x1F4CD;</text>
            <text class="info-text">{{ item.assetName || '待分配铺位' }}</text>
          </view>
          <view class="info-row">
            <view class="info-item half">
              <text class="info-label">面积</text>
              <text class="info-value">{{ item.proposedArea ? item.proposedArea + '㎡' : '-' }}</text>
            </view>
            <view class="info-item half">
              <text class="info-label">租金</text>
              <text class="info-value">{{ item.proposedRent ? formatMoney(item.proposedRent) + '/月' : '-' }}</text>
            </view>
          </view>
        </view>

        <!-- 底部 -->
        <view class="card-footer">
          <view class="deposit-info" v-if="item.intentionDepositStatus">
            <view class="deposit-dot" :class="'dot-' + getDepositType(item.intentionDepositStatus)"></view>
            <text class="deposit-text">意向金: {{ getDepositLabel(item.intentionDepositStatus) }}</text>
          </view>
          <text class="create-time">{{ formatRelativeTime(item.createTime) }}</text>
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
import { getIntentionPage } from '../api/intention'
import { formatRelativeTime, formatMoney } from '@/utils/format'

var activeStatus = ref('')
var loading = ref(false)
var refreshing = ref(false)
var noMore = ref(false)
var list = ref([])
var scrollHeight = ref(500)
var keyword = ref('')

var queryParams = reactive({
  page: 1,
  size: 20,
  intentionStatus: '',
  keyword: ''
})

// 搜索相关
var searchTimer = null
function onSearchInput() {
  if (searchTimer) clearTimeout(searchTimer)
  searchTimer = setTimeout(function() {
    doSearch()
  }, 500)
}

function doSearch() {
  queryParams.keyword = keyword.value.trim()
  loadData()
}

function clearSearch() {
  keyword.value = ''
  queryParams.keyword = ''
  loadData()
}

var statusTabs = [
  { key: '', label: '全部' },
  { key: 'ACTIVE', label: '有效' },
  { key: 'CONVERTED', label: '已转化' },
  { key: 'EXPIRED', label: '已过期' },
  { key: 'CANCELLED', label: '已取消' }
]

var statusMap = {
  ACTIVE: { label: '有效', type: 'success' },
  CONVERTED: { label: '已转化', type: 'primary' },
  EXPIRED: { label: '已过期', type: 'danger' },
  CANCELLED: { label: '已取消', type: 'info' }
}

function getStatusLabel(status) {
  return (statusMap[status] || {}).label || status || '未知'
}

function getStatusType(status) {
  return (statusMap[status] || {}).type || 'info'
}

var depositMap = {
  PAID: { label: '已缴', type: 'success' },
  UNPAID: { label: '未缴', type: 'warning' },
  PARTIAL: { label: '部分缴纳', type: 'warning' },
  REFUNDED: { label: '已退还', type: 'info' }
}

function getDepositLabel(status) {
  return (depositMap[status] || {}).label || status || '-'
}

function getDepositType(status) {
  return (depositMap[status] || {}).type || 'info'
}

onMounted(function() {
  var sysInfo = uni.getSystemInfoSync()
  scrollHeight.value = sysInfo.windowHeight - 132
  loadData()
})

async function loadData() {
  loading.value = true
  queryParams.page = 1
  queryParams.intentionStatus = activeStatus.value
  noMore.value = false
  try {
    var res = await getIntentionPage(queryParams)
    var data = res.data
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
    var res = await getIntentionPage(queryParams)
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
  uni.navigateTo({ url: '/pagesBusiness/intention/detail?id=' + id })
}

</script>

<style lang="scss" scoped>
.intention-page {
  min-height: 100vh;
  background-color: $bg-page;
  display: flex;
  flex-direction: column;
}

.search-bar {
  padding: 16rpx 32rpx;
  background: $bg-card;
}

.search-input-wrap {
  display: flex;
  align-items: center;
  background: $bg-page;
  border-radius: 40rpx;
  padding: 16rpx 24rpx;
}

.search-icon {
  font-size: 32rpx;
  margin-right: 12rpx;
  color: $text-muted;
}

.search-input {
  flex: 1;
  font-size: 28rpx;
  color: $text-primary;
}

.search-clear {
  font-size: 28rpx;
  color: $text-muted;
  padding: 8rpx;
}

.filter-tabs {
  white-space: nowrap;
  padding: 16rpx 32rpx;
  background: $bg-card;
  flex-shrink: 0;
}

.filter-tab {
  display: inline-block;
  padding: 12rpx 28rpx;
  border-radius: 40rpx;
  font-size: 26rpx;
  font-weight: 500;
  color: $text-secondary;
  background: $bg-page;
  border: 2rpx solid $border-color;
  margin-right: 16rpx;
  &.active { background: $brand-primary; color: #fff; border-color: $brand-primary; }
}

.intention-scroll { flex: 1; padding-bottom: 32rpx; }

.intention-card {
  background: $bg-card;
  border-radius: $radius-md;
  margin: 16rpx 32rpx;
  padding: 28rpx;
  box-shadow: $shadow-card;
  &:active { transform: scale(0.985); }
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20rpx;
}

.brand-info { display: flex; align-items: center; gap: 16rpx; flex: 1; min-width: 0; }

.brand-avatar {
  width: 72rpx; height: 72rpx; border-radius: 18rpx;
  background: linear-gradient(135deg, #667eea, #764ba2);
  display: flex; align-items: center; justify-content: center;
  flex-shrink: 0; font-size: 32rpx; font-weight: 600; color: #fff;
}

.brand-text { flex: 1; min-width: 0; }

.brand-name {
  display: block; font-size: 28rpx; font-weight: 600; color: $text-primary;
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}

.intention-no { display: block; font-size: 22rpx; color: $text-muted; margin-top: 4rpx; }

.status-badge {
  display: inline-flex; align-items: center; padding: 6rpx 16rpx;
  border-radius: 8rpx; font-size: 22rpx; font-weight: 600; flex-shrink: 0;
}

.status-success { background: #E6FFF5; color: $color-success; }
.status-primary { background: #E8EEFF; color: $brand-primary; }
.status-danger { background: #FFE8EB; color: $color-danger; }
.status-warning { background: #FFF8E6; color: #D49800; }
.status-info { background: #F0F2F5; color: $color-info; }

.card-body { padding-bottom: 16rpx; }

.info-item { display: flex; align-items: center; gap: 8rpx; margin-bottom: 8rpx; font-size: 24rpx; }
.info-icon { font-size: 24rpx; flex-shrink: 0; }
.info-text { color: $text-secondary; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }

.info-row { display: flex; gap: 24rpx; margin-top: 4rpx; }
.info-item.half { flex: 1; margin-bottom: 0; }
.info-label { font-size: 22rpx; color: $text-muted; margin-right: 8rpx; }
.info-value { font-size: 24rpx; color: $text-primary; font-weight: 500; }

.card-footer {
  display: flex; align-items: center; justify-content: space-between;
  padding-top: 16rpx; border-top: 2rpx solid $bg-page;
}

.deposit-info { display: flex; align-items: center; gap: 8rpx; }
.deposit-dot { width: 12rpx; height: 12rpx; border-radius: 50%; }
.dot-success { background: $color-success; }
.dot-warning { background: $color-warning; }
.dot-info { background: $color-info; }
.deposit-text { font-size: 22rpx; color: $text-secondary; }
.create-time { font-size: 22rpx; color: $text-muted; }

.loading-more { text-align: center; padding: 24rpx; font-size: 24rpx; color: $text-muted; }
</style>
