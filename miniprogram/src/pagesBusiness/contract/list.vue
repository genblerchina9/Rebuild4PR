<template>
  <view class="contract-page">
    <!-- 搜索栏 -->
    <view class="search-bar">
      <view class="search-input-wrap">
        <text class="search-icon">&#x1F50D;</text>
        <input
          class="search-input"
          type="text"
          placeholder="搜索合同号/商户/品牌"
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
      class="contract-scroll"
      :style="{ height: scrollHeight + 'px' }"
      @scrolltolower="loadMore"
      refresher-enabled
      :refresher-triggered="refreshing"
      @refresherrefresh="onRefresh"
    >
      <!-- 空状态 -->
      <view v-if="!loading && list.length === 0" class="page-empty">
        <text class="empty-icon">&#x1F4C4;</text>
        <text class="empty-text">暂无合同记录</text>
      </view>

      <!-- 合同卡片 -->
      <view
        v-for="item in list"
        :key="item.id"
        class="contract-card"
        @tap="showContractInfo(item)"
      >
        <!-- 头部: 合同号 + 状态 -->
        <view class="card-header">
          <text class="contract-no">{{ item.contractNo || '-' }}</text>
          <view class="status-badge" :class="'status-' + getStatusType(item.contractStatus)">
            <text>{{ getStatusLabel(item.contractStatus) }}</text>
          </view>
        </view>

        <!-- 商户信息 -->
        <view class="merchant-row">
          <view class="merchant-avatar">
            <text>{{ (item.brandName || item.merchantName || '?').charAt(0) }}</text>
          </view>
          <view class="merchant-info">
            <text class="merchant-name">{{ item.merchantName || '-' }}</text>
            <text class="brand-name">{{ item.brandName || '' }}</text>
          </view>
        </view>

        <!-- 合同信息 -->
        <view class="card-body">
          <view class="info-grid">
            <view class="grid-item">
              <text class="grid-label">铺位</text>
              <text class="grid-value">{{ item.assetName || '-' }}</text>
            </view>
            <view class="grid-item">
              <text class="grid-label">面积</text>
              <text class="grid-value">{{ item.leaseArea ? item.leaseArea + '㎡' : '-' }}</text>
            </view>
            <view class="grid-item">
              <text class="grid-label">基础租金</text>
              <text class="grid-value">{{ item.standardRent ? formatMoney(item.standardRent) : '-' }}</text>
            </view>
            <view class="grid-item">
              <text class="grid-label">类型</text>
              <text class="grid-value">{{ getContractTypeLabel(item.contractType) }}</text>
            </view>
            <view class="grid-item">
              <text class="grid-label">物业费</text>
              <text class="grid-value">{{ item.managementFee ? formatMoney(item.managementFee) : '-' }}</text>
            </view>
            <view class="grid-item">
              <text class="grid-label">保证金</text>
              <text class="grid-value">{{ item.depositAmount ? formatMoney(item.depositAmount) : '-' }}</text>
            </view>
          </view>
        </view>

        <!-- 底部: 合同期限 -->
        <view class="card-footer">
          <view class="date-range">
            <text class="date-label">合同期</text>
            <text class="date-value">{{ formatDate(item.contractStart) }} ~ {{ formatDate(item.contractEnd) }}</text>
          </view>
          <view v-if="isExpiringSoon(item.contractEnd)" class="expiring-tag">
            <text>即将到期</text>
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

    <!-- 合同信息弹窗(简要展示) -->
    <view v-if="showModal" class="modal-mask" @tap="showModal = false">
      <view class="modal-content" @tap.stop>
        <text class="modal-title">合同信息</text>
        <view class="modal-body">
          <view class="modal-row">
            <text class="modal-key">合同编号</text>
            <text class="modal-val">{{ selectedItem.contractNo || '-' }}</text>
          </view>
          <view class="modal-row">
            <text class="modal-key">商户</text>
            <text class="modal-val">{{ selectedItem.merchantName || '-' }}</text>
          </view>
          <view class="modal-row">
            <text class="modal-key">品牌</text>
            <text class="modal-val">{{ selectedItem.brandName || '-' }}</text>
          </view>
          <view class="modal-row">
            <text class="modal-key">铺位</text>
            <text class="modal-val">{{ selectedItem.assetName || '-' }}</text>
          </view>
          <view class="modal-row">
            <text class="modal-key">合同期限</text>
            <text class="modal-val">{{ formatDate(selectedItem.contractStart) }} ~ {{ formatDate(selectedItem.contractEnd) }}</text>
          </view>
          <view class="modal-row">
            <text class="modal-key">基础租金</text>
            <text class="modal-val">{{ selectedItem.standardRent ? formatMoney(selectedItem.standardRent) + ' 元' : '-' }}</text>
          </view>
          <view class="modal-row">
            <text class="modal-key">物业费</text>
            <text class="modal-val">{{ selectedItem.managementFee ? formatMoney(selectedItem.managementFee) + ' 元' : '-' }}</text>
          </view>
          <view class="modal-row">
            <text class="modal-key">面积</text>
            <text class="modal-val">{{ selectedItem.leaseArea ? selectedItem.leaseArea + ' ㎡' : '-' }}</text>
          </view>
          <view class="modal-row">
            <text class="modal-key">保证金</text>
            <text class="modal-val">{{ selectedItem.depositAmount ? formatMoney(selectedItem.depositAmount) + ' 元' : '-' }}</text>
          </view>
          <view class="modal-row">
            <text class="modal-key">签约人</text>
            <text class="modal-val">{{ selectedItem.signPerson || '-' }}</text>
          </view>
          <view class="modal-row">
            <text class="modal-key">签约公司</text>
            <text class="modal-val">{{ selectedItem.signCompany || '-' }}</text>
          </view>
          <view class="modal-row">
            <text class="modal-key">类型</text>
            <text class="modal-val">{{ getContractTypeLabel(selectedItem.contractType) }}</text>
          </view>
          <view class="modal-row">
            <text class="modal-key">状态</text>
            <text class="modal-val">{{ getStatusLabel(selectedItem.contractStatus) }}</text>
          </view>
        </view>
        <view class="modal-footer" @tap="showModal = false">
          <text>关闭</text>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { getContractPage } from '../api/contract'
import { formatDate, formatMoney } from '@/utils/format'

var activeStatus = ref('')
var loading = ref(false)
var refreshing = ref(false)
var noMore = ref(false)
var list = ref([])
var scrollHeight = ref(500)
var showModal = ref(false)
var selectedItem = ref({})
var keyword = ref('')

var queryParams = reactive({
  page: 1,
  size: 20,
  contractStatus: '',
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
  { key: 'ACTIVE', label: '生效中' },
  { key: 'PENDING_EFFECTIVE', label: '待生效' },
  { key: 'DRAFT', label: '草稿' },
  { key: 'PENDING', label: '待审批' },
  { key: 'EXPIRED', label: '已到期' },
  { key: 'TERMINATED', label: '已终止' }
]

var statusMap = {
  DRAFT: { label: '草稿', type: 'info' },
  PENDING: { label: '待审批', type: 'warning' },
  ACTIVE: { label: '生效中', type: 'success' },
  PENDING_EFFECTIVE: { label: '待生效', type: 'warning' },
  EXPIRED: { label: '已到期', type: 'warning' },
  TERMINATED: { label: '已终止', type: 'danger' }
}

function getStatusLabel(s) { return (statusMap[s] || {}).label || s || '未知' }
function getStatusType(s) { return (statusMap[s] || {}).type || 'info' }

function getContractTypeLabel(type) {
  var map = { NEW: '新签', RENEWAL: '续签' }
  return map[type] || type || '-'
}

function isExpiringSoon(contractEnd) {
  if (!contractEnd) return false
  var diff = new Date(contractEnd).getTime() - Date.now()
  return diff > 0 && diff < 90 * 24 * 60 * 60 * 1000
}

onMounted(function() {
  var sysInfo = uni.getSystemInfoSync()
  scrollHeight.value = sysInfo.windowHeight - 132
  loadData()
})

async function loadData() {
  loading.value = true
  queryParams.page = 1
  queryParams.contractStatus = activeStatus.value
  noMore.value = false
  try {
    var res = await getContractPage(queryParams)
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
    var res = await getContractPage(queryParams)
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

function showContractInfo(item) {
  selectedItem.value = item
  showModal.value = true
}

</script>

<style lang="scss" scoped>
.contract-page {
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
  white-space: nowrap; padding: 16rpx 32rpx; background: $bg-card; flex-shrink: 0;
}

.filter-tab {
  display: inline-block; padding: 12rpx 28rpx; border-radius: 40rpx;
  font-size: 26rpx; font-weight: 500; color: $text-secondary;
  background: $bg-page; border: 2rpx solid $border-color; margin-right: 16rpx;
  &.active { background: $brand-primary; color: #fff; border-color: $brand-primary; }
}

.contract-scroll { flex: 1; padding-bottom: 32rpx; }

.contract-card {
  background: $bg-card; border-radius: $radius-md;
  margin: 16rpx 32rpx; padding: 28rpx; box-shadow: $shadow-card;
  &:active { transform: scale(0.985); }
}

.card-header {
  display: flex; align-items: center; justify-content: space-between; margin-bottom: 16rpx;
}

.contract-no {
  font-size: 26rpx; font-weight: 600; color: $brand-primary;
  font-family: 'Courier New', monospace;
}

.status-badge {
  display: inline-flex; align-items: center; padding: 4rpx 16rpx;
  border-radius: 8rpx; font-size: 22rpx; font-weight: 600; flex-shrink: 0;
}

.status-success { background: #E6FFF5; color: $color-success; }
.status-primary { background: #E8EEFF; color: $brand-primary; }
.status-danger { background: #FFE8EB; color: $color-danger; }
.status-info { background: #F0F2F5; color: $color-info; }

.merchant-row {
  display: flex; align-items: center; gap: 16rpx; margin-bottom: 16rpx;
}

.merchant-avatar {
  width: 64rpx; height: 64rpx; border-radius: 16rpx;
  background: linear-gradient(135deg, #4facfe, #00f2fe);
  display: flex; align-items: center; justify-content: center;
  flex-shrink: 0; font-size: 28rpx; font-weight: 600; color: #fff;
}

.merchant-info { flex: 1; min-width: 0; }

.merchant-name {
  display: block; font-size: 28rpx; font-weight: 600; color: $text-primary;
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}

.brand-name {
  display: block; font-size: 22rpx; color: $text-muted; margin-top: 2rpx;
}

.card-body { margin-bottom: 16rpx; }

.info-grid {
  display: flex; flex-wrap: wrap; gap: 0;
}

.grid-item {
  width: 50%; display: flex; flex-direction: column;
  padding: 8rpx 0; box-sizing: border-box;
}

.grid-label { font-size: 22rpx; color: $text-muted; }
.grid-value { font-size: 24rpx; color: $text-primary; font-weight: 500; margin-top: 4rpx; }

.card-footer {
  display: flex; align-items: center; justify-content: space-between;
  padding-top: 16rpx; border-top: 2rpx solid $bg-page;
}

.date-range { display: flex; align-items: center; gap: 8rpx; }
.date-label { font-size: 22rpx; color: $text-muted; }
.date-value { font-size: 22rpx; color: $text-secondary; }

.expiring-tag {
  padding: 4rpx 12rpx; border-radius: 8rpx;
  background: #FFE8EB; font-size: 20rpx; font-weight: 600; color: $color-danger;
}

.loading-more { text-align: center; padding: 24rpx; font-size: 24rpx; color: $text-muted; }

// 弹窗
.modal-mask {
  position: fixed; top: 0; left: 0; right: 0; bottom: 0;
  background: rgba(0, 0, 0, 0.5); display: flex;
  align-items: flex-end; justify-content: center; z-index: 100;
}

.modal-content {
  width: 100%; background: $bg-card;
  border-radius: 32rpx 32rpx 0 0; padding: 40rpx 32rpx;
  max-height: 80vh;
}

.modal-title {
  display: block; font-size: 32rpx; font-weight: 600; color: $text-primary;
  text-align: center; margin-bottom: 32rpx;
}

.modal-body {
  max-height: 60vh; overflow-y: auto;
}

.modal-row {
  display: flex; padding: 16rpx 0; font-size: 26rpx;
  &:not(:last-child) { border-bottom: 2rpx solid $bg-page; }
}

.modal-key { color: $text-secondary; width: 160rpx; flex-shrink: 0; }
.modal-val { color: $text-primary; flex: 1; text-align: right; font-weight: 500; }

.modal-footer {
  margin-top: 32rpx; height: 80rpx; border-radius: $radius-sm;
  background: $brand-primary; color: #fff;
  display: flex; align-items: center; justify-content: center;
  font-size: 28rpx; font-weight: 600;
  &:active { opacity: 0.85; }
}
</style>
