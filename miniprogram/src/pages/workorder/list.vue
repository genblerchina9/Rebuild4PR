<template>
  <view class="wo-page">
    <!-- 渐变标题头 -->
    <view class="grad-head" :style="{ paddingTop: statusBarPx + 'px' }">
      <view class="decor"></view>
      <view class="g-title">工单管理</view>
      <view class="g-sub">{{ summaryText }}</view>
    </view>

    <!-- 胶囊筛选 -->
    <scroll-view scroll-x class="filters" :show-scrollbar="false">
      <view class="filters-inner">
        <view
          v-for="tab in filterTabs"
          :key="tab.key"
          :class="['filter', { on: activeFilter === tab.key }]"
          @tap="switchFilter(tab.key)"
        >
          <text>{{ tab.label }}</text>
        </view>
      </view>
    </scroll-view>

    <!-- 工单列表 -->
    <scroll-view
      scroll-y
      class="wo-scroll"
      :style="{ height: scrollHeight + 'px' }"
      @scrolltolower="loadMore"
      refresher-enabled
      :refresher-triggered="refreshing"
      @refresherrefresh="onRefresh"
    >
      <!-- 空状态 -->
      <view v-if="!loading && list.length === 0" class="empty">
        <AppIcon name="workorder" color="#C7C7CC" :size="80" />
        <text class="empty-text">暂无工单</text>
      </view>

      <!-- 工单列表（白卡） -->
      <view class="list-card" v-if="list.length > 0">
        <view
          v-for="item in list"
          :key="item.id"
          class="li-item"
          @tap="goDetail(item.id)"
        >
          <view class="li-ico" :style="{ background: iconBg(item.status, item.priority) }">
            <AppIcon :name="getTypeIcon(item.orderType)" color="#1C1C1E" :size="36" />
          </view>
          <view class="li-txt">
            <text class="li-t">{{ item.title }}</text>
            <text class="li-s">{{ getTypeLabel(item.orderType) }} · {{ item.locationDesc || '未指定位置' }}</text>
          </view>
          <view class="li-right">
            <view :class="['badge', 'badge--' + getStatusType(item.status)]">
              <text>{{ getStatusLabel(item.status) }}</text>
            </view>
            <text class="li-time">{{ formatRelativeTime(item.createTime) }}</text>
          </view>
        </view>
      </view>

      <view v-if="loading" class="loading-more"><text>加载中...</text></view>
      <view v-if="!loading && noMore && list.length > 0" class="loading-more"><text>没有更多了</text></view>
    </scroll-view>

    <!-- 浮动新建 -->
    <view class="fab" @tap="goCreate">
      <AppIcon name="plus" color="#FFFFFF" :size="52" />
    </view>
  </view>
</template>

<script setup>
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { getMyTodo, getMyCreated, getPool, getMyDone } from '@/api/workOrder'
import { formatRelativeTime } from '@/utils/format'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const statusBarPx = ref(0)

const isMerchant = computed(() => userStore.isMerchant)

const filterTabs = computed(() => {
  const tabs = [
    { key: 'todo', label: '待办' },
    { key: 'created', label: '我创建的' },
    { key: 'done', label: '已完成' }
  ]
  if (!isMerchant.value) {
    tabs.splice(2, 0, { key: 'pool', label: '工单池' })
  }
  return tabs
})

watch(() => userStore.activeIdentity, (newVal, oldVal) => {
  if (newVal !== oldVal) {
    activeFilter.value = 'todo'
    loadData()
  }
})

const activeFilter = ref(isMerchant.value ? 'created' : 'todo')
const loading = ref(false)
const refreshing = ref(false)
const noMore = ref(false)
const list = ref([])
const scrollHeight = ref(500)

const queryParams = reactive({
  page: 1,
  size: 20
})

const summaryText = computed(() => {
  const n = list.value.length
  return activeFilter.value === 'todo' ? '待处理 ' + n + ' 项'
    : activeFilter.value === 'created' ? '我创建的 ' + n + ' 项'
    : activeFilter.value === 'pool' ? '工单池 ' + n + ' 项可抢单'
    : '已完成 ' + n + ' 项'
})

const statusMap = {
  PENDING: { label: '待派单', type: 'primary' },
  PENDING_APPROVAL: { label: '审批中', type: 'warning' },
  POOL: { label: '工单池', type: 'primary' },
  ASSIGNED: { label: '待处理', type: 'warning' },
  PROCESSING: { label: '处理中', type: 'warning' },
  SUSPENDED: { label: '已挂起', type: 'info' },
  COMPLETED: { label: '已完成', type: 'success' },
  VERIFIED: { label: '已验收', type: 'success' },
  CLOSED: { label: '已关闭', type: 'info' },
  CANCELLED: { label: '已取消', type: 'info' }
}

function getStatusLabel(status) {
  return (statusMap[status] || {}).label || status || '未知'
}
function getStatusType(status) {
  return (statusMap[status] || {}).type || 'info'
}
function getTypeIcon(type) {
  const icons = { REPAIR: 'workorderRepair', INSPECTION: 'workorderInspect', OTHER: 'workorderOther' }
  return icons[type] || 'workorder'
}
function getTypeLabel(type) {
  const labels = { REPAIR: '报修', INSPECTION: '巡检', OTHER: '其他' }
  return labels[type] || type || '其他'
}
// 根据状态/优先级返回图标背景色
function iconBg(status, priority) {
  if (status === 'COMPLETED' || status === 'VERIFIED') return '#EAFBEF'
  if (status === 'CLOSED' || status === 'CANCELLED') return '#F2F4F8'
  if (priority === 'URGENT' || priority === 'HIGH') return '#FFEEEE'
  if (status === 'PROCESSING') return '#FFF1E0'
  return '#EBF3FF'
}

onMounted(() => {
  const sysInfo = uni.getSystemInfoSync()
  statusBarPx.value = sysInfo.statusBarHeight || 0
  // 头部(状态栏+标题区约88px) + 筛选(约56px) + tabbar(50+安全区)
  const headH = statusBarPx.value + 88
  const filterH = 56
  const bottomH = 50 + (sysInfo.safeAreaInsets ? sysInfo.safeAreaInsets.bottom : 34)
  scrollHeight.value = sysInfo.windowHeight - headH - filterH - bottomH
})

onShow(() => {
  loadData()
})

async function loadData() {
  loading.value = true
  queryParams.page = 1
  noMore.value = false
  try {
    const apiFn = activeFilter.value === 'todo'
      ? getMyTodo
      : activeFilter.value === 'created'
        ? getMyCreated
        : activeFilter.value === 'done'
          ? getMyDone
          : getPool
    const res = await apiFn(queryParams)
    const data = res.data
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
    const apiFn = activeFilter.value === 'todo'
      ? getMyTodo
      : activeFilter.value === 'created'
        ? getMyCreated
        : activeFilter.value === 'done'
          ? getMyDone
          : getPool
    const res = await apiFn(queryParams)
    const data = res.data
    if (data && data.records) {
      list.value.push(...data.records)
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

function switchFilter(key) {
  activeFilter.value = key
  loadData()
}

function goDetail(id) {
  uni.navigateTo({ url: '/pagesWorkorder/workorder/detail?id=' + id })
}

function goCreate() {
  uni.navigateTo({ url: '/pagesWorkorder/workorder/create' })
}
</script>

<style lang="scss" scoped>
.wo-page {
  min-height: 100vh;
  background: #F4F6FB;
  display: flex;
  flex-direction: column;
}

/* 渐变标题头 */
.grad-head {
  position: relative;
  background: linear-gradient(160deg, #5B8DEF 0%, #3B6FE0 55%, #2F5BC9 100%);
  padding: 16rpx 36rpx 40rpx;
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

/* 滚动区 */
.wo-scroll {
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
  width: 76rpx;
  height: 76rpx;
  border-radius: 24rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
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
  display: flex;
  flex-direction: column;
  align-items: center;
}
.empty-text {
  font-size: 28rpx;
  color: #9AA3B2;
  display: block;
  margin-top: 20rpx;
}

/* 加载更多 */
.loading-more {
  text-align: center;
  padding: 28rpx;
  font-size: 24rpx;
  color: #B8BFCC;
}

/* 浮动新建 */
.fab {
  position: fixed;
  right: 40rpx;
  bottom: 180rpx;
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
</style>
