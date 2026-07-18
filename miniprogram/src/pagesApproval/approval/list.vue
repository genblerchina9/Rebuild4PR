<template>
  <view class="ap-page">
    <!-- 渐变标题头（紫） -->
    <view class="grad-head">
      <view class="decor"></view>
      <view class="g-title">审批中心</view>
      <view class="g-sub">{{ activeTab === 'todo' ? '待审批 ' + todoCount + ' 项' : '已审批 ' + list.length + ' 项' }}</view>
    </view>

    <!-- 胶囊筛选（待审批/已审批） -->
    <scroll-view scroll-x class="filters" :show-scrollbar="false">
      <view class="filters-inner">
        <view :class="['filter', { on: activeTab === 'todo' }]" @tap="switchTab('todo')">
          <text>待审批</text>
          <view v-if="todoCount > 0" class="filter-badge">
            <text>{{ todoCount > 99 ? '99+' : todoCount }}</text>
          </view>
        </view>
        <view :class="['filter', { on: activeTab === 'done' }]" @tap="switchTab('done')">
          <text>已审批</text>
        </view>
      </view>
    </scroll-view>

    <!-- 列表 -->
    <scroll-view
      scroll-y
      class="ap-scroll"
      :style="{ height: scrollHeight + 'px' }"
      @scrolltolower="loadMore"
      refresher-enabled
      :refresher-triggered="refreshing"
      @refresherrefresh="onRefresh"
    >
      <!-- 空状态 -->
      <view v-if="!loading && list.length === 0" class="empty">
        <AppIcon name="approval" color="#C7C7CC" :size="80" />
        <text class="empty-text">{{ activeTab === 'todo' ? '暂无待审批事项' : '暂无审批记录' }}</text>
      </view>

      <!-- 审批卡列表 -->
      <view class="list-card" v-if="list.length > 0">
        <view
          v-for="item in list"
          :key="item.id"
          class="li-item"
          @tap="goDetail(item.id)"
        >
          <view class="li-ico" :style="{ background: getBizTypeIconBg(item.businessType) }">
            <AppIcon :name="getBizTypeIcon(item.businessType)" color="#1C1C1E" :size="36" />
          </view>
          <view class="li-txt">
            <view class="li-top">
              <view class="biz-tag" :style="{ background: getBizTypeColor(item.businessType) }">
                <text>{{ getBizTypeLabel(item.businessType) }}</text>
              </view>
              <text class="li-t">{{ item.businessTitle || item.taskName || '审批任务' }}</text>
            </view>
            <text class="li-s">申请人：{{ item.assigneeName || '-' }}</text>
            <text class="li-s2">编号 {{ item.processInstanceId || '-' }} · {{ formatRelativeTime(activeTab === 'todo' ? item.receiveTime : item.completeTime) }}</text>
          </view>
          <view class="li-right">
            <view :class="['badge', 'badge--' + getActionType(item)]">
              <text>{{ getActionLabel(item) }}</text>
            </view>
            <view v-if="activeTab === 'todo'" class="li-hint">
              <text>去处理 </text>
              <AppIcon name="arrowRight" color="#C7C7CC" :size="24" />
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
import { getTodoTasks, getDoneTasks } from '../api/task'
import { formatRelativeTime } from '@/utils/format'

const activeTab = ref('todo')
const loading = ref(false)
const refreshing = ref(false)
const noMore = ref(false)
const list = ref([])
const todoCount = ref(0)
const scrollHeight = ref(500)

const queryParams = reactive({
  page: 1,
  size: 20
})

// 业务类型映射
var bizTypeMap = {
  CONTRACT: { label: '合同', color: '#E8EEFF', iconBg: '#F3EEFF', icon: 'contract' },
  BILLING: { label: '账单', color: '#FFF8E6', iconBg: '#FFF1E0', icon: 'finance' },
  RENOVATION: { label: '筹备', color: '#E6FFF5', iconBg: '#EAFBEF', icon: 'renovation' },
  INTENTION: { label: '意向', color: '#FFE8EB', iconBg: '#FFEEEE', icon: 'intention' },
  TERMINATION: { label: '终止', color: '#F0F2F5', iconBg: '#F2F4F8', icon: 'termination' },
  WORK_ORDER: { label: '工单', color: '#E8F4FF', iconBg: '#EBF3FF', icon: 'workorder' }
}

function getBizTypeLabel(type) {
  return (bizTypeMap[type] || {}).label || type || '其他'
}

function getBizTypeColor(type) {
  return (bizTypeMap[type] || {}).color || '#F0F2F5'
}

function getBizTypeIconBg(type) {
  return (bizTypeMap[type] || {}).iconBg || '#F2F4F8'
}

/**
 * 获取业务类型图标语义名
 * @param {string} type
 * @returns {string}
 */
function getBizTypeIcon(type) {
  return (bizTypeMap[type] || {}).icon || 'list'
}

function getActionLabel(item) {
  if (item.taskStatus === 'PENDING') return '待处理'
  if (item.action === 'APPROVE') return '已通过'
  if (item.action === 'REJECT') return '已驳回'
  if (item.action === 'TRANSFER') return '已转办'
  if (item.taskStatus === 'COMPLETED') return '已处理'
  return item.taskStatus || '待处理'
}

function getActionType(item) {
  if (item.taskStatus === 'PENDING') return 'warning'
  if (item.action === 'APPROVE') return 'success'
  if (item.action === 'REJECT') return 'danger'
  return 'info'
}

onMounted(function() {
  var sysInfo = uni.getSystemInfoSync()
  var statusBarH = sysInfo.statusBarHeight || 0
  // 渐变头部(~180rpx) + 筛选(~80rpx) = ~260rpx => approx 130px
  scrollHeight.value = sysInfo.windowHeight - 180
  loadData()
})

async function loadData() {
  loading.value = true
  queryParams.page = 1
  noMore.value = false
  try {
    var apiFn = activeTab.value === 'todo' ? getTodoTasks : getDoneTasks
    var res = await apiFn(queryParams)
    var data = res.data
    if (data && data.records) {
      list.value = data.records
      noMore.value = data.records.length < queryParams.size
      if (activeTab.value === 'todo') {
        todoCount.value = data.total || 0
      }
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
    var apiFn = activeTab.value === 'todo' ? getTodoTasks : getDoneTasks
    var res = await apiFn(queryParams)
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

function switchTab(tab) {
  activeTab.value = tab
  loadData()
}

function goDetail(id) {
  uni.navigateTo({ url: '/pagesApproval/approval/detail?id=' + id })
}

</script>

<style lang="scss" scoped>
.ap-page {
  min-height: 100vh;
  background: #F4F6FB;
  display: flex;
  flex-direction: column;
}

/* 渐变标题头（紫） */
.grad-head {
  position: relative;
  background: linear-gradient(160deg, #9B8CFF 0%, #722ED1 100%);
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
  gap: 8rpx;
  padding: 14rpx 34rpx;
  border-radius: 36rpx;
  font-size: 26rpx;
  color: #6E7585;
  background: #fff;
  box-shadow: 0 4rpx 12rpx rgba(28,34,48,0.05);
  flex-shrink: 0;
}
.filter.on {
  background: #722ED1;
  color: #fff;
  font-weight: 600;
}
.filter-badge {
  min-width: 32rpx;
  height: 32rpx;
  border-radius: 16rpx;
  background: #FFEEEE;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 0 8rpx;
}
.filter-badge text {
  font-size: 20rpx;
  color: #F5483B;
  line-height: 1;
}
.filter.on .filter-badge {
  background: rgba(255,255,255,0.3);
}
.filter.on .filter-badge text {
  color: #fff;
}

.ap-scroll {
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
.li-txt {
  flex: 1;
  min-width: 0;
}
.li-top {
  display: flex;
  align-items: center;
  gap: 10rpx;
}
.biz-tag {
  display: inline-flex;
  align-items: center;
  padding: 4rpx 14rpx;
  border-radius: 10rpx;
  flex-shrink: 0;
}
.biz-tag text {
  font-size: 20rpx;
  font-weight: 600;
  color: #1A1F36;
}
.li-t {
  font-size: 28rpx;
  font-weight: 600;
  color: #1A1F36;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  flex: 1;
  min-width: 0;
}
.li-s {
  display: block;
  font-size: 24rpx;
  color: #9AA3B2;
  margin-top: 8rpx;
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
  gap: 10rpx;
}
.li-hint {
  font-size: 22rpx;
  color: #722ED1;
  font-weight: 500;
  display: flex;
  align-items: center;
  gap: 4rpx;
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

.loading-more {
  text-align: center;
  padding: 28rpx;
  font-size: 24rpx;
  color: #B8BFCC;
}
</style>
