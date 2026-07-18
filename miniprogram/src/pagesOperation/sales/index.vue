<template>
  <view class="sl-page">
    <!-- 渐变标题头（蓝） -->
    <view class="grad-head">
      <view class="decor"></view>
      <view class="g-title">销售上报</view>
      <view class="g-sub">共 {{ list.length }} 条填报记录</view>

      <!-- 今日填报状态条 -->
      <view class="today-bar" :class="{ submitted: todaySubmitted }">
        <view class="today-left">
          <AppIcon :name="todaySubmitted ? 'check' : 'sales'" color="#FFFFFF" :size="36" />
          <view class="today-text">
            <text class="today-title">{{ todaySubmitted ? '今日已填报 ' + todayCount + ' 次' : '今日未填报' }}</text>
            <text class="today-date">{{ todayDate }}</text>
          </view>
        </view>
        <view class="today-action" @tap="goSubmit">
          <text>{{ todaySubmitted ? '再次填报' : '立即填报' }}</text>
        </view>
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
      class="sl-scroll"
      :style="{ height: scrollHeight + 'px' }"
      @scrolltolower="loadMore"
      refresher-enabled
      :refresher-triggered="refreshing"
      @refresherrefresh="onRefresh"
    >
      <!-- 空状态 -->
      <view v-if="!loading && list.length === 0" class="empty">
        <AppIcon name="sales" color="#C7C7CC" :size="80" />
        <text class="empty-text">暂无填报记录</text>
      </view>

      <!-- 填报卡列表 -->
      <view class="list-card" v-if="list.length > 0">
        <view
          v-for="item in list"
          :key="item.id"
          class="li-item"
          @tap="goDetail(item.id)"
        >
          <view class="li-ico" :style="{ background: iconBg(item.status) }">
            <AppIcon name="sales" color="#1C1C1E" :size="36" />
          </view>
          <view class="li-txt">
            <text class="li-t">¥ {{ formatMoney(item.salesAmount) }}</text>
            <text class="li-s">{{ item.reportDate }} · {{ item.reportMonth || '' }}</text>
            <text v-if="item.remark" class="li-s2">{{ item.remark }}</text>
          </view>
          <view class="li-right">
            <view :class="['badge', 'badge--' + getStatusType(item.status)]">
              <text>{{ getStatusLabel(item.status) }}</text>
            </view>
            <text class="li-time">{{ formatRelativeTime(item.createTime) }}</text>
            <view v-if="item.status === 'PENDING'" class="li-actions">
              <text class="act-edit" @tap.stop="goEdit(item)">修改</text>
              <text class="act-withdraw" @tap.stop="handleWithdraw(item)">撤回</text>
            </view>
          </view>
        </view>
      </view>

      <view v-if="loading" class="loading-more"><text>加载中...</text></view>
      <view v-if="!loading && noMore && list.length > 0" class="loading-more"><text>没有更多了</text></view>
    </scroll-view>

    <!-- 浮动新建 -->
    <view class="fab" @tap="goSubmit">
      <AppIcon name="plus" color="#FFFFFF" :size="52" />
    </view>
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
var todayCount = ref(0)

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

// 图标软背景
function iconBg(s) {
  if (s === 'APPROVED') return '#EAFBEF'
  if (s === 'REJECTED') return '#FFEEEE'
  if (s === 'WITHDRAWN') return '#F2F4F8'
  return '#FFF1E0'
}

onMounted(function() {
  var sysInfo = uni.getSystemInfoSync()
  scrollHeight.value = sysInfo.windowHeight - 320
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
      todayCount.value = res.data.count || 0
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
.sl-page {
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

/* 今日状态条（嵌入头部） */
.today-bar {
  margin-top: 28rpx;
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: rgba(255,255,255,0.22);
  border-radius: 28rpx;
  padding: 22rpx 24rpx;
  position: relative;
  z-index: 2;
}
.today-bar.submitted {
  background: rgba(255,255,255,0.28);
}
.today-left {
  display: flex;
  align-items: center;
  flex: 1;
  min-width: 0;
}
.today-icon {
  font-size: 44rpx;
  margin-right: 16rpx;
  flex-shrink: 0;
}
.today-text {
  flex: 1;
  min-width: 0;
}
.today-title {
  display: block;
  font-size: 28rpx;
  font-weight: 600;
  color: #fff;
}
.today-date {
  display: block;
  font-size: 22rpx;
  color: rgba(255,255,255,0.85);
  margin-top: 4rpx;
}
.today-action {
  padding: 12rpx 26rpx;
  border-radius: 32rpx;
  background: rgba(255,255,255,0.95);
  font-size: 24rpx;
  font-weight: 600;
  color: #3B6FE0;
  flex-shrink: 0;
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

.sl-scroll {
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
  font-size: 30rpx;
  font-weight: 700;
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
.li-actions {
  display: flex;
  gap: 16rpx;
  margin-top: 8rpx;
  justify-content: flex-end;
}
.act-edit {
  font-size: 22rpx;
  color: #3B6FE0;
  font-weight: 500;
}
.act-withdraw {
  font-size: 22rpx;
  color: #F5483B;
  font-weight: 500;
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

/* FAB */
.fab {
  position: fixed;
  right: 40rpx;
  bottom: 80rpx;
  width: 104rpx;
  height: 104rpx;
  border-radius: 32rpx;
  background: linear-gradient(135deg, #5B8DEF, #3B6FE0);
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 12rpx 32rpx rgba(59,111,224,0.35);
  z-index: 48;
}
.fab-icon {
  font-size: 52rpx;
  color: #fff;
  font-weight: 300;
}
</style>
