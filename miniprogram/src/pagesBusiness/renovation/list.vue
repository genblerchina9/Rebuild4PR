<template>
  <view class="rn-page">
    <!-- 渐变标题头（青） -->
    <view class="grad-head">
      <view class="decor"></view>
      <view class="g-title">开业筹备</view>
      <view class="g-sub">共 {{ list.length }} 条筹备记录</view>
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
      class="rn-scroll"
      :style="{ height: scrollHeight + 'px' }"
      @scrolltolower="loadMore"
      refresher-enabled
      :refresher-triggered="refreshing"
      @refresherrefresh="onRefresh"
    >
      <!-- 空状态 -->
      <view v-if="!loading && list.length === 0" class="empty">
        <AppIcon name="renovation" color="#C7C7CC" :size="80" />
        <text class="empty-text">暂无筹备记录</text>
      </view>

      <!-- 筹备卡列表（白卡） -->
      <view class="rn-card" v-for="item in list" :key="item.id" @tap="goDetail(item.id)">
        <view class="li-item">
          <view class="li-ico" :style="{ background: iconBg(item.status) }">
            <AppIcon name="renovation" color="#1C1C1E" :size="36" />
          </view>
          <view class="li-txt">
            <text class="li-t">{{ item.merchantName || '-' }}</text>
            <text class="li-s">{{ item.shopName || '-' }} · {{ getRenovationTypeLabel(item.renovationType) }}</text>
          </view>
          <view class="li-right">
            <view :class="['badge', 'badge--' + getStatusType(item.status)]">
              <text>{{ getStatusLabel(item.status) }}</text>
            </view>
            <text class="li-time">{{ getProgressPercent(item.status) }}%</text>
          </view>
        </view>

        <!-- 进度条 -->
        <view class="prog-wrap">
          <view class="prog-bar-bg">
            <view class="prog-bar-fill" :style="{ width: getProgressPercent(item.status) + '%' }"></view>
          </view>
          <view class="prog-meta">
            <text class="prog-sub">{{ item.contractNo || '无合同' }} · {{ formatDate(item.applyDate) }}~{{ formatDate(item.plannedEndDate) }}</text>
            <view class="step-dots">
              <view v-for="(step, idx) in steps" :key="idx"
                class="step-dot"
                :class="{ done: idx < getStepIndex(item.status), current: idx === getStepIndex(item.status) }">
              </view>
            </view>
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

// 图标软背景（按状态）
function iconBg(s) {
  if (s === 'OPENED' || s === 'PENDING_OPENING') return '#EAFBEF'
  if (s === 'REVIEW_REJECTED') return '#FFEEEE'
  if (s === 'RENOVATING' || s === 'REVIEW_APPROVED') return '#EBF3FF'
  return '#FFF1E0'
}

onMounted(function() {
  var sysInfo = uni.getSystemInfoSync()
  scrollHeight.value = sysInfo.windowHeight - 200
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
.rn-page {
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

.rn-scroll {
  flex: 1;
}

/* 筹备白卡 */
.rn-card {
  background: #fff;
  border-radius: 32rpx;
  margin: 0 28rpx 24rpx;
  padding: 8rpx 28rpx 24rpx;
  box-shadow: 0 8rpx 28rpx rgba(28,34,48,0.05);
}
.li-item {
  display: flex;
  align-items: center;
  gap: 22rpx;
  padding: 26rpx 0 20rpx;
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
.li-right {
  text-align: right;
  flex-shrink: 0;
}
.li-time {
  display: block;
  font-size: 22rpx;
  color: #13C2C2;
  margin-top: 8rpx;
  font-weight: 600;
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

/* 进度条 */
.prog-wrap {
  padding-top: 4rpx;
}
.prog-bar-bg {
  height: 12rpx;
  background: #F2F4F8;
  border-radius: 6rpx;
  overflow: hidden;
}
.prog-bar-fill {
  height: 100%;
  border-radius: 6rpx;
  background: linear-gradient(90deg, #36CFC9, #13C2C2);
}
.prog-meta {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 14rpx;
}
.prog-sub {
  font-size: 22rpx;
  color: #B8BFCC;
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  margin-right: 16rpx;
}
.step-dots {
  display: flex;
  align-items: center;
  gap: 10rpx;
  flex-shrink: 0;
}
.step-dot {
  width: 14rpx; height: 14rpx;
  border-radius: 50%;
  background: #E4E8F0;
}
.step-dot.done {
  background: #33A45E;
}
.step-dot.current {
  background: #13C2C2;
  width: 24rpx;
  border-radius: 8rpx;
}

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
