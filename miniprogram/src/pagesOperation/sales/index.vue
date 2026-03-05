<template>
  <view class="sales-page">
    <!-- 今日填报状态卡片 -->
    <view class="today-card" :class="{ submitted: todaySubmitted }">
      <view class="today-left">
        <text class="today-icon">{{ todaySubmitted ? '\u2705' : '\uD83D\uDCCA' }}</text>
        <view class="today-text">
          <text class="today-title">{{ todaySubmitted ? '今日已填报' : '今日未填报' }}</text>
          <text class="today-date">{{ todayDate }}</text>
        </view>
      </view>
      <view v-if="!todaySubmitted" class="today-action" @tap="goSubmit">
        <text>立即填报</text>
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
      class="list-scroll"
      :style="{ height: scrollHeight + 'px' }"
      @scrolltolower="loadMore"
      refresher-enabled
      :refresher-triggered="refreshing"
      @refresherrefresh="onRefresh"
    >
      <!-- 空状态 -->
      <view v-if="!loading && list.length === 0" class="empty-state">
        <text class="empty-icon">&#x1F4CA;</text>
        <text class="empty-text">暂无填报记录</text>
      </view>

      <!-- 填报卡片 -->
      <view
        v-for="item in list"
        :key="item.id"
        class="card"
        @tap="goDetail(item.id)"
      >
        <view class="card-header">
          <view class="card-title-wrap">
            <text class="card-date">{{ item.reportDate }}</text>
            <text class="card-month">{{ item.reportMonth }}</text>
          </view>
          <view class="status-badge" :class="'status-' + getStatusType(item.status)">
            <text>{{ getStatusLabel(item.status) }}</text>
          </view>
        </view>

        <view class="card-body">
          <view class="amount-row">
            <text class="amount-label">销售金额</text>
            <text class="amount-value">&#xA5; {{ formatMoney(item.salesAmount) }}</text>
          </view>
          <view v-if="item.remark" class="remark-row">
            <text class="remark-text">{{ item.remark }}</text>
          </view>
        </view>

        <view class="card-footer">
          <text class="card-time">{{ formatRelativeTime(item.createTime) }}</text>
          <view class="card-actions">
            <text v-if="item.status === 'PENDING'" class="action-link action-edit" @tap.stop="goEdit(item)">
              修改
            </text>
            <text v-if="item.status === 'PENDING'" class="action-link action-withdraw" @tap.stop="handleWithdraw(item)">
              撤回
            </text>
          </view>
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
import { onPullDownRefresh, onShow } from '@dcloudio/uni-app'
import { getSalesReportList, withdrawSalesReport, checkTodayReport } from '../api/salesReport'
import { formatMoney, formatRelativeTime } from '@/utils/format'

var activeStatus = ref('')
var loading = ref(false)
var refreshing = ref(false)
var noMore = ref(false)
var list = ref([])
var scrollHeight = ref(500)
var todaySubmitted = ref(false)
var todayDate = ref('')

var queryParams = reactive({
  page: 1,
  size: 20,
  status: ''
})

var statusTabs = [
  { key: '', label: '全部' },
  { key: 'PENDING', label: '待审核' },
  { key: 'APPROVED', label: '已通过' },
  { key: 'REJECTED', label: '已驳回' }
]

var statusMap = {
  PENDING: { label: '待审核', type: 'warning' },
  APPROVED: { label: '已通过', type: 'success' },
  REJECTED: { label: '已驳回', type: 'danger' },
  WITHDRAWN: { label: '已撤回', type: 'info' }
}

function getStatusLabel(s) { return (statusMap[s] || {}).label || s || '未知' }
function getStatusType(s) { return (statusMap[s] || {}).type || 'info' }

onMounted(function() {
  var sysInfo = uni.getSystemInfoSync()
  // today card(~160rpx) + filter tabs(~80rpx) = ~240rpx => approx 80px
  scrollHeight.value = sysInfo.windowHeight - 200
  loadData()
  checkToday()
})

onShow(function() {
  // 从填报页返回时刷新
  checkToday()
  loadData()
})

async function checkToday() {
  try {
    var res = await checkTodayReport()
    if (res.data) {
      todaySubmitted.value = !!res.data.submitted
      todayDate.value = res.data.date || ''
    }
  } catch (e) {
    // silent
  }
}

async function loadData() {
  loading.value = true
  queryParams.page = 1
  queryParams.status = activeStatus.value
  noMore.value = false
  try {
    var res = await getSalesReportList(queryParams)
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
    var res = await getSalesReportList(queryParams)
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
  await checkToday()
  refreshing.value = false
}

function switchStatus(key) {
  activeStatus.value = key
  loadData()
}

function goSubmit() {
  uni.navigateTo({ url: '/pagesOperation/sales/form' })
}

function goEdit(item) {
  uni.navigateTo({ url: '/pagesOperation/sales/form?id=' + item.id + '&salesAmount=' + item.salesAmount + '&reportDate=' + item.reportDate + '&remark=' + encodeURIComponent(item.remark || '') })
}

function goDetail(id) {
  uni.navigateTo({ url: '/pagesOperation/sales/detail?id=' + id })
}

function handleWithdraw(item) {
  uni.showModal({
    title: '确认撤回',
    content: '确认撤回该填报记录？撤回后数据将被删除。',
    success: async function(res) {
      if (!res.confirm) return
      try {
        await withdrawSalesReport(item.id)
        uni.showToast({ title: '已撤回', icon: 'success' })
        loadData()
        checkToday()
      } catch (e) {
        uni.showToast({ title: e.message || '撤回失败', icon: 'none' })
      }
    }
  })
}

onPullDownRefresh(async function() {
  await loadData()
  await checkToday()
  uni.stopPullDownRefresh()
})
</script>

<style lang="scss" scoped>
.sales-page {
  min-height: 100vh;
  background: $bg-page;
  display: flex;
  flex-direction: column;
}

/* Today card */
.today-card {
  display: flex; align-items: center; justify-content: space-between;
  margin: 16rpx 32rpx; padding: 24rpx; border-radius: $radius-md;
  background: linear-gradient(135deg, #FF6B6B, #FF8E8E); color: #fff;
  box-shadow: 0 4rpx 16rpx rgba(255, 107, 107, 0.3);
}
.today-card.submitted {
  background: linear-gradient(135deg, #10B981, #34D399);
  box-shadow: 0 4rpx 16rpx rgba(16, 185, 129, 0.3);
}
.today-left { display: flex; align-items: center; }
.today-icon { font-size: 48rpx; margin-right: 16rpx; }
.today-text {}
.today-title { display: block; font-size: 28rpx; font-weight: 600; }
.today-date { display: block; font-size: 22rpx; opacity: 0.85; margin-top: 2rpx; }
.today-action {
  padding: 12rpx 28rpx; border-radius: 999rpx;
  background: rgba(255, 255, 255, 0.25); font-size: 26rpx; font-weight: 500;
  &:active { background: rgba(255, 255, 255, 0.35); }
}

/* Filter tabs */
.filter-tabs {
  white-space: nowrap; padding: 12rpx 32rpx; background: $bg-card; flex-shrink: 0;
}
.filter-tab {
  display: inline-block; padding: 10rpx 24rpx; border-radius: 40rpx;
  font-size: 26rpx; font-weight: 500; color: $text-secondary;
  background: $bg-page; border: 2rpx solid $border-color; margin-right: 12rpx;
  &.active { background: $brand-primary; color: #fff; border-color: $brand-primary; }
}

.list-scroll { flex: 1; padding-bottom: 32rpx; }

/* Card */
.card {
  background: $bg-card; border-radius: $radius-md;
  margin: 12rpx 32rpx; padding: 24rpx; box-shadow: $shadow-card;
  &:active { transform: scale(0.985); }
}

.card-header {
  display: flex; align-items: flex-start; justify-content: space-between; margin-bottom: 16rpx;
}
.card-title-wrap {}
.card-date { display: block; font-size: 28rpx; font-weight: 600; color: $text-primary; }
.card-month { display: block; font-size: 22rpx; color: $text-muted; margin-top: 2rpx; }

.status-badge {
  display: inline-flex; align-items: center; padding: 6rpx 16rpx;
  border-radius: 8rpx; font-size: 22rpx; font-weight: 600; flex-shrink: 0;
}
.status-success { background: #E6FFF5; color: $color-success; }
.status-warning { background: #FFF8E6; color: #D49800; }
.status-danger { background: #FFF0F0; color: $color-danger; }
.status-info { background: #F0F2F5; color: $color-info; }

.card-body { margin-bottom: 12rpx; }
.amount-row { display: flex; align-items: baseline; justify-content: space-between; }
.amount-label { font-size: 24rpx; color: $text-muted; }
.amount-value { font-size: 32rpx; font-weight: bold; color: $text-primary; }
.remark-row { margin-top: 8rpx; }
.remark-text { font-size: 22rpx; color: $text-secondary; }

.card-footer {
  display: flex; align-items: center; justify-content: space-between;
  padding-top: 12rpx; border-top: 1rpx solid $bg-page;
}
.card-time { font-size: 22rpx; color: $text-muted; }
.card-actions { display: flex; gap: 20rpx; }
.action-link { font-size: 24rpx; font-weight: 500; }
.action-edit { color: $brand-primary; }
.action-withdraw { color: $color-danger; }

.empty-state {
  display: flex; flex-direction: column; align-items: center;
  justify-content: center; padding: 120rpx 0;
}
.empty-icon { font-size: 80rpx; margin-bottom: 16rpx; }
.empty-text { font-size: 28rpx; color: $text-muted; }

.loading-more { text-align: center; padding: 24rpx; font-size: 24rpx; color: $text-muted; }
</style>
