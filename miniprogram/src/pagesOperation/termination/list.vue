<template>
  <view class="tm-page">
    <!-- 渐变标题头（蓝） -->
    <view class="grad-head">
      <view class="decor"></view>
      <view class="g-title">退场管理</view>
      <view class="g-sub">共 {{ list.length }} 条退场记录</view>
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
      class="tm-scroll"
      :style="{ height: scrollHeight + 'px' }"
      @scrolltolower="loadMore"
      refresher-enabled
      :refresher-triggered="refreshing"
      @refresherrefresh="onRefresh"
    >
      <!-- 空状态 -->
      <view v-if="!loading && list.length === 0" class="empty">
        <AppIcon name="termination" color="#C7C7CC" :size="80" />
        <text class="empty-text">暂无退场记录</text>
      </view>

      <!-- 退场卡列表 -->
      <view class="list-card" v-if="list.length > 0">
        <view
          v-for="item in list"
          :key="item.id"
          class="li-item"
          @tap="goDetail(item.id)"
        >
          <view class="li-ico" :style="{ background: iconBg(item.status) }">
            <AppIcon name="termination" color="#1C1C1E" :size="36" />
          </view>
          <view class="li-txt">
            <text class="li-t">{{ item.merchantName || '-' }}</text>
            <text class="li-s">{{ item.terminationNo || '-' }} · {{ item.shopName || '-' }}</text>
            <text class="li-s2">{{ getTypeLabel(item.terminationType) }} · 退场 {{ formatDate(item.exitDate) }}</text>
          </view>
          <view class="li-right">
            <view :class="['badge', 'badge--' + getStatusType(item.status)]">
              <text>{{ getStatusLabel(item.status) }}</text>
            </view>
            <view class="step-dots">
              <view v-for="(step, idx) in steps" :key="idx"
                class="step-dot"
                :class="{ done: idx < getStepIndex(item), current: idx === getStepIndex(item) }">
              </view>
            </view>
            <text class="li-time">{{ getStepLabel(item) }}</text>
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

// 图标软背景（按状态）
function iconBg(s) {
  if (s === 'COMPLETED') return '#EAFBEF'
  if (s === 'CANCELLED') return '#FFEEEE'
  if (s === 'PENDING' || s === 'TERMINATING') return '#FFF1E0'
  return '#EBF3FF'
}

onMounted(function() {
  var sysInfo = uni.getSystemInfoSync()
  scrollHeight.value = sysInfo.windowHeight - 200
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
.tm-page {
  min-height: 100vh;
  background: #F4F6FB;
  display: flex;
  flex-direction: column;
}

/* 渐变标题头（蓝） */
.grad-head {
  position: relative;
  background: linear-gradient(160deg, #5B8DEF 0%, #3B6FE0 55%, #2F5BC9 100%);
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
  background: #3B6FE0;
  color: #fff;
  font-weight: 600;
}

.tm-scroll {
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
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 8rpx;
}
.li-time {
  font-size: 22rpx;
  color: #B8BFCC;
}

/* 进度点 */
.step-dots {
  display: flex;
  align-items: center;
  gap: 8rpx;
}
.step-dot {
  width: 12rpx; height: 12rpx;
  border-radius: 50%;
  background: #E4E8F0;
}
.step-dot.done {
  background: #33A45E;
}
.step-dot.current {
  background: #3B6FE0;
  width: 20rpx;
  border-radius: 6rpx;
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
