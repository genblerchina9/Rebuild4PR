<template>
  <view class="finance-page">
    <scroll-view
      scroll-y
      class="finance-scroll"
      :style="{ height: scrollHeight + 'px' }"
      refresher-enabled
      :refresher-triggered="refreshing"
      @refresherrefresh="onRefresh"
      @scrolltolower="loadMore"
    >
      <!-- KPI 概览 -->
      <view class="kpi-section">
        <view class="kpi-card main-kpi">
          <text class="kpi-title">应收总额</text>
          <text class="kpi-amount">¥{{ formatMoney(summary.totalAmount) }}</text>
        </view>
        <view class="kpi-row">
          <view class="kpi-card small-kpi">
            <text class="kpi-num success">¥{{ formatMoney(summary.paidAmount) }}</text>
            <text class="kpi-desc">已收金额</text>
          </view>
          <view class="kpi-card small-kpi">
            <text class="kpi-num danger">¥{{ formatMoney(summary.overdueAmount) }}</text>
            <text class="kpi-desc">逾期金额</text>
          </view>
          <view class="kpi-card small-kpi">
            <text class="kpi-num primary">{{ summary.collectionRate || '0' }}%</text>
            <text class="kpi-desc">收缴率</text>
          </view>
        </view>
      </view>

      <!-- 搜索栏 + 月份筛选 -->
      <view class="search-bar">
        <view class="search-input-wrap">
          <AppIcon name="search" color="#9AA3B2" :size="32" />
          <input
            class="search-input"
            type="text"
            placeholder="搜索商户/合同号"
            v-model="keyword"
            @confirm="doSearch"
            @input="onSearchInput"
          />
          <AppIcon v-if="keyword" name="close" color="#9AA3B2" :size="28" @tap="clearSearch" />
        </view>
        <picker mode="date" fields="month" :value="selectedMonth" @change="onMonthChange" class="month-picker">
          <view class="month-picker-btn">
            <text>{{ formatPickerMonth(selectedMonth) }}</text>
            <AppIcon name="arrowDown" color="#9AA3B2" :size="24" />
          </view>
        </picker>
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
          <view v-if="tab.count > 0" class="tab-count">
            <text>{{ tab.count }}</text>
          </view>
        </view>
      </scroll-view>

      <!-- 账单列表 -->
      <view v-if="!loading && list.length === 0" class="page-empty">
        <AppIcon name="finance" color="#C7C7CC" :size="80" />
        <text class="empty-text">暂无账单记录</text>
      </view>

      <!-- 月份汇总 -->
      <view v-if="list.length > 0" class="month-header">
        <text class="month-title">{{ formatMonthTitle(selectedMonth) }}</text>
        <view class="month-summary">
          <text class="month-total">应收: ¥{{ formatMoney(monthSummary.totalAmount) }}</text>
          <text class="month-paid">已收: ¥{{ formatMoney(monthSummary.paidAmount) }}</text>
        </view>
      </view>

      <!-- 账单列表 -->
      <view
        v-for="item in list"
        :key="item.id"
        class="bill-card"
        @tap="goDetail(item)"
      >
        <view class="bill-header">
          <view class="bill-info">
            <text class="bill-merchant">{{ item.merchantName || '-' }}</text>
            <text class="bill-no">{{ item.contractNo || '' }}</text>
          </view>
          <view class="bill-status" :class="'st-' + getBillStatusType(item.status)">
            <text>{{ getBillStatusLabel(item.status) }}</text>
          </view>
        </view>

        <view class="bill-body">
          <view class="bill-amount-row">
            <view class="bill-amount-item">
              <text class="amount-label">应收</text>
              <text class="amount-value">¥{{ formatMoney(item.planAmount) }}</text>
            </view>
            <view class="bill-amount-item">
              <text class="amount-label">已收</text>
              <text class="amount-value paid">¥{{ formatMoney(item.paidAmount) }}</text>
            </view>
            <view class="bill-amount-item">
              <text class="amount-label">欠款</text>
              <text class="amount-value" :class="{ overdue: getOwed(item) > 0 }">¥{{ formatMoney(getOwed(item)) }}</text>
            </view>
          </view>
        </view>

        <view class="bill-footer">
          <text class="bill-date">到期日 {{ formatDate(item.dueDate) }}</text>
          <view v-if="isOverdue(item)" class="overdue-tag">
            <text>已逾期</text>
          </view>
        </view>
      </view>

      <!-- 加载更多 -->
      <view v-if="loading" class="loading-more"><text>加载中...</text></view>
      <view v-if="!loading && noMore && list.length > 0" class="loading-more"><text>没有更多了</text></view>
    </scroll-view>
  </view>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { getPaymentPlanPage } from '../api/paymentPlan'
import { useUserStore } from '@/stores/user'
import { formatDate, formatMoney } from '@/utils/format'

const userStore = useUserStore()

var activeStatus = ref('')
var loading = ref(false)
var refreshing = ref(false)
var noMore = ref(false)
var list = ref([])
var scrollHeight = ref(500)
var summary = ref({ totalAmount: 0, paidAmount: 0, overdueAmount: 0, collectionRate: 0 })
var keyword = ref('')

// 月份筛选：默认当前月份
function getCurrentMonth() {
  var now = new Date()
  var year = now.getFullYear()
  var month = String(now.getMonth() + 1).padStart(2, '0')
  return year + '-' + month
}
var selectedMonth = ref(getCurrentMonth())
var monthSummary = ref({ totalAmount: 0, paidAmount: 0 })

var queryParams = reactive({ page: 1, size: 20, status: '', keyword: '', month: '' })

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

// 月份选择
function onMonthChange(e) {
  selectedMonth.value = e.detail.value
  loadData()
}

function formatPickerMonth(month) {
  if (!month) return '选择月份'
  var parts = month.split('-')
  return parts[0] + '年' + parseInt(parts[1]) + '月'
}

function formatMonthTitle(month) {
  if (!month) return ''
  var parts = month.split('-')
  return parts[0] + '年' + parseInt(parts[1]) + '月'
}

var statusTabs = [
  { key: '', label: '全部', count: 0 },
  { key: 'PLAN', label: '计划', count: 0 },
  { key: 'PENDING', label: '待收', count: 0 },
  { key: 'PARTIAL', label: '部分收', count: 0 },
  { key: 'OVERDUE', label: '逾期', count: 0 },
  { key: 'PAID', label: '已收', count: 0 }
]

var statusMap = {
  PENDING: { label: '待收款', type: 'warning' },
  CONFIRMED: { label: '已确认', type: 'info' },
  PARTIAL: { label: '部分收款', type: 'primary' },
  PAID: { label: '已收款', type: 'success' },
  OVERDUE: { label: '已逾期', type: 'danger' }
}

function getBillStatusLabel(s) { return (statusMap[s] || {}).label || s || '未知' }
function getBillStatusType(s) { return (statusMap[s] || {}).type || 'info' }

function getOwed(item) {
  return Math.max(0, (Number(item.planAmount) || 0) - (Number(item.paidAmount) || 0))
}

function isOverdue(item) {
  if (!item.dueDate) return false
  return item.status === 'OVERDUE' || (item.status !== 'PAID' && new Date(item.dueDate).getTime() < Date.now())
}

onMounted(function() {
  var sysInfo = uni.getSystemInfoSync()
  scrollHeight.value = sysInfo.windowHeight
  loadSummary()
  loadData()
})

async function loadSummary() {
  try {
    // 加载所有账单（不分状态）来计算汇总
    var summaryParams = { page: 1, size: 9999 }
    // 只有当前身份是商户身份时，才按商户ID过滤
    if (userStore.isMerchant) {
      var merchantId = userStore.currentMerchant ? userStore.currentMerchant.merchantId : userStore.merchantId
      if (merchantId) {
        summaryParams.merchantId = merchantId
      }
    }
    var res = await getPaymentPlanPage(summaryParams)
    var data = res.data
    var records = (data && data.records) ? data.records : (Array.isArray(data) ? data : [])
    var totalAmount = 0
    var paidAmount = 0
    var overdueAmount = 0
    for (var i = 0; i < records.length; i++) {
      var r = records[i]
      totalAmount += Number(r.planAmount) || 0
      paidAmount += Number(r.paidAmount) || 0
      if (r.status === 'OVERDUE' || (r.status !== 'PAID' && r.dueDate && new Date(r.dueDate).getTime() < Date.now())) {
        overdueAmount += Math.max(0, (Number(r.planAmount) || 0) - (Number(r.paidAmount) || 0))
      }
    }
    var rate = totalAmount > 0 ? Math.round(paidAmount / totalAmount * 100) : 0
    summary.value = {
      totalAmount: totalAmount,
      paidAmount: paidAmount,
      overdueAmount: overdueAmount,
      collectionRate: rate
    }
  } catch (e) { /* 静默 */ }
}

async function loadData() {
  loading.value = true
  queryParams.page = 1
  queryParams.status = activeStatus.value
  noMore.value = false

  // 将月份转换为日期范围
  if (selectedMonth.value) {
    var parts = selectedMonth.value.split('-')
    var year = parseInt(parts[0])
    var month = parseInt(parts[1])
    // 月初
    var startDate = year + '-' + String(month).padStart(2, '0') + '-01'
    // 月末（获取该月最后一天）
    var lastDay = new Date(year, month, 0).getDate()
    var endDate = year + '-' + String(month).padStart(2, '0') + '-' + String(lastDay).padStart(2, '0')
    queryParams.dueDateStart = startDate
    queryParams.dueDateEnd = endDate
  } else {
    delete queryParams.dueDateStart
    delete queryParams.dueDateEnd
  }

  // 只有当前身份是商户身份时，才按商户ID过滤
  // 商管身份（isMerchant=false）应该看到所有账单
  if (userStore.isMerchant) {
    var merchantId = userStore.currentMerchant ? userStore.currentMerchant.merchantId : userStore.merchantId
    if (merchantId) {
      queryParams.merchantId = merchantId
    } else {
      delete queryParams.merchantId
    }
  } else {
    delete queryParams.merchantId
  }
  try {
    var res = await getPaymentPlanPage(queryParams)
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
    // 计算当月汇总
    var total = 0
    var paid = 0
    for (var i = 0; i < list.value.length; i++) {
      total += Number(list.value[i].planAmount) || 0
      paid += Number(list.value[i].paidAmount) || 0
    }
    monthSummary.value = { totalAmount: total, paidAmount: paid }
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
    var res = await getPaymentPlanPage(queryParams)
    var data = res.data
    if (data && data.records) {
      list.value = list.value.concat(data.records)
      noMore.value = data.records.length < queryParams.size
    } else { noMore.value = true }
  } catch (e) { queryParams.page-- }
  finally { loading.value = false }
}

async function onRefresh() {
  refreshing.value = true
  await Promise.all([loadSummary(), loadData()])
  refreshing.value = false
}

function switchStatus(key) {
  activeStatus.value = key
  loadData()
}

function goDetail(item) {
  uni.navigateTo({ url: '/pagesBusiness/finance/payment?id=' + item.id + '&contractId=' + (item.contractId || '') })
}

</script>

<style lang="scss" scoped>
.finance-page { min-height: 100vh; background-color: $bg-page; display: flex; flex-direction: column; }

.search-bar {
  display: flex;
  align-items: center;
  gap: 16rpx;
  padding: 16rpx 32rpx;
  background: $bg-card;
}

.search-input-wrap {
  flex: 1;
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

.month-picker { flex-shrink: 0; }
.month-picker-btn {
  display: flex;
  align-items: center;
  gap: 8rpx;
  padding: 16rpx 20rpx;
  background: $bg-page;
  border-radius: 40rpx;
  font-size: 26rpx;
  color: $text-primary;
}
.picker-arrow { font-size: 20rpx; color: $text-muted; }

.finance-scroll { flex: 1; }

// KPI 区域
.kpi-section { padding: 24rpx 32rpx 0; }

.kpi-card {
  background: $bg-card; border-radius: $radius-md; box-shadow: $shadow-card;
}

.main-kpi {
  padding: 32rpx; margin-bottom: 16rpx; text-align: center;
  background: linear-gradient(135deg, #2563EB, #3B82F6); color: #fff;
}
.kpi-title { display: block; font-size: 24rpx; opacity: 0.85; }
.kpi-amount { display: block; font-size: 48rpx; font-weight: 700; margin-top: 8rpx; }

.kpi-row { display: flex; gap: 16rpx; margin-bottom: 8rpx; }
.small-kpi { flex: 1; padding: 24rpx 16rpx; text-align: center; }
.kpi-num { display: block; font-size: 28rpx; font-weight: 700; }
.kpi-num.success { color: $color-success; }
.kpi-num.danger { color: $color-danger; }
.kpi-num.primary { color: $brand-primary; }
.kpi-desc { display: block; font-size: 22rpx; color: $text-muted; margin-top: 4rpx; }

// 筛选
.filter-tabs { white-space: nowrap; padding: 16rpx 32rpx; flex-shrink: 0; }
.filter-tab {
  display: inline-flex; align-items: center; gap: 6rpx;
  padding: 12rpx 28rpx; border-radius: 40rpx;
  font-size: 26rpx; font-weight: 500; color: $text-secondary;
  background: $bg-card; border: 2rpx solid $border-color; margin-right: 16rpx;
  &.active { background: $brand-primary; color: #fff; border-color: $brand-primary; }
}
.tab-count {
  min-width: 32rpx; height: 32rpx; border-radius: 16rpx;
  background: $color-danger; display: inline-flex; align-items: center; justify-content: center;
  font-size: 20rpx; color: #fff; padding: 0 6rpx;
}

// 账单卡片
.bill-card {
  background: $bg-card; border-radius: $radius-md;
  margin: 16rpx 32rpx; padding: 28rpx; box-shadow: $shadow-card;
  &:active { transform: scale(0.985); }
}
.bill-header { display: flex; align-items: center; justify-content: space-between; margin-bottom: 16rpx; }
.bill-info { flex: 1; min-width: 0; }
.bill-merchant {
  display: block; font-size: 28rpx; font-weight: 600; color: $text-primary;
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}
.bill-no { display: block; font-size: 22rpx; color: $text-muted; margin-top: 4rpx; }
.bill-status {
  padding: 6rpx 16rpx; border-radius: 8rpx; font-size: 22rpx; font-weight: 600; flex-shrink: 0;
}
.st-warning { background: #FFF8E6; color: #D49800; }
.st-primary { background: #E8EEFF; color: $brand-primary; }
.st-success { background: #E6FFF5; color: $color-success; }
.st-danger { background: #FFE8EB; color: $color-danger; }
.st-info { background: #F0F2F5; color: $color-info; }

.bill-body { margin-bottom: 16rpx; }
.bill-amount-row { display: flex; gap: 0; }
.bill-amount-item { flex: 1; text-align: center; }
.amount-label { display: block; font-size: 22rpx; color: $text-muted; }
.amount-value { display: block; font-size: 26rpx; font-weight: 600; color: $text-primary; margin-top: 4rpx; }
.amount-value.paid { color: $color-success; }
.amount-value.overdue { color: $color-danger; }

.bill-footer {
  display: flex; align-items: center; justify-content: space-between;
  padding-top: 16rpx; border-top: 2rpx solid $bg-page;
}
.bill-date { font-size: 22rpx; color: $text-muted; }
.overdue-tag{
  padding: 4rpx 12rpx; border-radius: 8rpx;
  background: #FFE8EB; font-size: 20rpx; font-weight: 600; color: $color-danger;
}

.loading-more { text-align: center; padding: 24rpx; font-size: 24rpx; color: $text-muted; }

// 月份分组样式
.month-group { margin-bottom: 16rpx; }
.month-header {
  display: flex; align-items: center; justify-content: space-between;
  padding: 20rpx 32rpx 16rpx;
  background: $bg-page;
}
.month-title {
  font-size: 28rpx; font-weight: 700; color: $text-primary;
}
.month-summary {
  display: flex; gap: 16rpx;
}
.month-total {
  font-size: 24rpx; color: $text-primary; font-weight: 500;
}
.month-paid {
  font-size: 24rpx; color: $color-success; font-weight: 500;
}
</style>
