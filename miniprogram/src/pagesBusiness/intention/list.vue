<template>
  <view class="it-page">
    <!-- 渐变标题头（青） -->
    <view class="grad-head">
      <view class="decor"></view>
      <view class="g-title">招商意向</view>
      <view class="g-sub">共 {{ list.length }} 条意向记录</view>

      <!-- 搜索栏（嵌入头部） -->
      <view class="head-search">
        <AppIcon name="search" color="#9AA3B2" :size="32" />
        <input
          class="hs-input"
          type="text"
          placeholder="搜索品牌/商户"
          placeholder-class="hs-ph"
          v-model="keyword"
          @confirm="doSearch"
          @input="onSearchInput"
        />
        <AppIcon v-if="keyword" name="close" color="#9AA3B2" :size="28" @tap="clearSearch" />
      </view>
    </view>

    <!-- 胶囊筛选 -->
    <scroll-view scroll-x class="filters" :show-scrollbar="false">
      <view class="filters-inner">
        <view
          v-for="tab in statusTabs"
          :key="tab.key"
          :class="['filter', { on: activeStatus === tab.key }]"
          @tap="switchStatus(tab.key)"
        >
          <text>{{ tab.label }}</text>
        </view>
      </view>
    </scroll-view>

    <!-- 列表 -->
    <scroll-view
      scroll-y
      class="it-scroll"
      :style="{ height: scrollHeight + 'px' }"
      @scrolltolower="loadMore"
      refresher-enabled
      :refresher-triggered="refreshing"
      @refresherrefresh="onRefresh"
    >
      <!-- 空状态 -->
      <view v-if="!loading && list.length === 0" class="empty">
        <AppIcon name="intention" color="#C7C7CC" :size="80" />
        <text class="empty-text">暂无意向记录</text>
      </view>

      <!-- 意向卡列表 -->
      <view class="list-card" v-if="list.length > 0">
        <view
          v-for="item in list"
          :key="item.id"
          class="li-item"
          @tap="goDetail(item.id)"
        >
          <view class="li-ico" :style="{ background: iconBg(item.status) }">
            <AppIcon name="intention" color="#1C1C1E" :size="36" />
          </view>
          <view class="li-txt">
            <text class="li-t">{{ item.brandName || '未知品牌' }}</text>
            <text class="li-s">{{ item.merchantName || '-' }} · {{ item.assetName || '待分配铺位' }}</text>
            <text class="li-s2">{{ item.proposedArea ? item.proposedArea + '㎡' : '-' }} · {{ item.proposedRent ? formatMoney(item.proposedRent) + '/月' : '-' }} · 意向金: {{ getDepositLabel(item.intentionDepositStatus) }}</text>
          </view>
          <view class="li-right">
            <view :class="['badge', 'badge--' + getStatusType(item.intentionStatus)]">
              <text>{{ getStatusLabel(item.intentionStatus) }}</text>
            </view>
            <text class="li-time">{{ formatRelativeTime(item.createTime) }}</text>
          </view>
        </view>
      </view>

      <view v-if="loading" class="loading-more"><text>加载中...</text></view>
      <view v-if="!loading && noMore && list.length > 0" class="loading-more"><text>没有更多了</text></view>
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

// 图标软背景（按状态）
function iconBg(s) {
  if (s === 'ACTIVE') return '#E6FAF9'
  if (s === 'CONVERTED') return '#EBF3FF'
  if (s === 'EXPIRED' || s === 'CANCELLED') return '#F2F4F8'
  return '#E6FAF9'
}

onMounted(function() {
  var sysInfo = uni.getSystemInfoSync()
  scrollHeight.value = sysInfo.windowHeight - 260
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
.it-page {
  min-height: 100vh;
  background: #F4F6FB;
  display: flex;
  flex-direction: column;
}

/* 渐变标题头（青） */
.grad-head {
  position: relative;
  background: linear-gradient(160deg, #36CFC9 0%, #13C2C2 100%);
  padding: 32rpx 36rpx 40rpx;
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
.g-title {
  font-size: 42rpx;
  font-weight: 800;
  color: #fff;
  position: relative;
  z-index: 2;
}
.g-sub {
  font-size: 24rpx;
  color: rgba(255,255,255,0.85);
  margin-top: 10rpx;
  position: relative;
  z-index: 2;
}

/* 搜索栏（嵌入头部） */
.head-search {
  margin-top: 24rpx;
  display: flex;
  align-items: center;
  background: rgba(255,255,255,0.96);
  border-radius: 36rpx;
  padding: 14rpx 26rpx;
  position: relative;
  z-index: 2;
  box-shadow: 0 6rpx 18rpx rgba(19,194,194,0.14);
}
.hs-icon {
  font-size: 28rpx;
  margin-right: 14rpx;
  color: #9AA3B2;
}
.hs-input {
  flex: 1;
  font-size: 26rpx;
  color: #1A1F36;
}
.hs-ph {
  color: #B8BFCC;
}
.hs-clear {
  font-size: 26rpx;
  color: #9AA3B2;
  padding: 6rpx;
}

/* 胶囊筛选 */
.filters {
  white-space: nowrap;
  padding: 24rpx 28rpx 16rpx;
  flex-shrink: 0;
}
.filters-inner {
  display: inline-flex;
  gap: 18rpx;
}
.filter {
  display: inline-flex;
  align-items: center;
  padding: 14rpx 34rpx;
  border-radius: 36rpx;
  font-size: 26rpx;
  color: #6E7585;
  background: #fff;
  box-shadow: 0 4rpx 12rpx rgba(28,34,48,0.05);
  flex-shrink: 0;
}
.filter.on {
  background: #13C2C2;
  color: #fff;
  font-weight: 600;
}

.it-scroll {
  flex: 1;
}

/* 白卡列表 */
.list-card {
  background: #fff;
  border-radius: 32rpx;
  margin: 0 28rpx 28rpx;
  padding: 8rpx 28rpx;
  box-shadow: 0 8rpx 28rpx rgba(28,34,48,0.05);
}
.li-item {
  display: flex;
  align-items: center;
  gap: 22rpx;
  padding: 26rpx 0;
  border-bottom: 1rpx solid #F2F4F8;
}
.li-item:last-child {
  border-bottom: none;
}
.li-ico {
  width: 76rpx; height: 76rpx;
  border-radius: 22rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}
.li-emoji {
  font-size: 36rpx;
}
.li-txt {
  flex: 1;
  min-width: 0;
}
.li-t {
  display: block;
  font-size: 28rpx;
  font-weight: 600;
  color: #1A1F36;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.li-s {
  display: block;
  font-size: 24rpx;
  color: #9AA3B2;
  margin-top: 6rpx;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.li-s2 {
  display: block;
  font-size: 22rpx;
  color: #B8BFCC;
  margin-top: 4rpx;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.li-right {
  text-align: right;
  flex-shrink: 0;
}
.li-time {
  display: block;
  font-size: 22rpx;
  color: #B8BFCC;
  margin-top: 8rpx;
}

/* 状态徽章 */
.badge {
  display: inline-block;
  padding: 5rpx 18rpx;
  border-radius: 20rpx;
  font-size: 22rpx;
  font-weight: 600;
}
.badge--primary { background: #EBF3FF; color: #3B6FE0; }
.badge--success { background: #EAFBEF; color: #33A45E; }
.badge--warning { background: #FFF1E0; color: #FA8C16; }
.badge--danger { background: #FFEEEE; color: #F5483B; }
.badge--info { background: #F2F4F8; color: #6E7585; }

/* 空状态 */
.empty {
  text-align: center;
  padding: 140rpx 0;
}
.empty-icon {
  font-size: 96rpx;
  display: block;
}
.empty-text {
  font-size: 28rpx;
  color: #9AA3B2;
  display: block;
  margin-top: 20rpx;
}

.loading-more {
  text-align: center;
  padding: 28rpx;
  font-size: 24rpx;
  color: #B8BFCC;
}
</style>
