<template>
  <view class="detail-page">
    <!-- 加载中 -->
    <view v-if="loading" class="loading-wrap">
      <text>加载中...</text>
    </view>

    <view v-else-if="!detail" class="empty-state">
      <text class="empty-icon">&#x26A0;</text>
      <text class="empty-text">退场记录不存在</text>
    </view>

    <scroll-view v-else scroll-y class="detail-scroll" :style="{ height: scrollHeight + 'px' }">
      <!-- 状态卡片 -->
      <view class="status-card" :class="'status-bg-' + getStatusType(detail.status)">
        <text class="status-icon">{{ getStatusIcon(detail.status) }}</text>
        <view class="status-text-wrap">
          <text class="status-title">{{ getStatusLabel(detail.status) }}</text>
          <text class="status-desc">{{ detail.terminationNo }}</text>
        </view>
      </view>

      <!-- 审批时间线 -->
      <view v-if="timeline.length > 0" class="section-card">
        <view class="section-header">
          <text class="section-icon">&#x23F0;</text>
          <text class="section-title">审批进度</text>
        </view>
        <view class="timeline">
          <view
            v-for="(node, idx) in timeline"
            :key="idx"
            class="timeline-item"
            :class="{ done: node.action, current: !node.action && idx === currentNodeIdx }"
          >
            <view class="timeline-dot"></view>
            <view v-if="idx < timeline.length - 1" class="timeline-line"></view>
            <view class="timeline-content">
              <view class="timeline-header">
                <text class="timeline-name">{{ node.nodeName }}</text>
                <text v-if="node.action" class="timeline-action" :class="node.action === 'approve' || node.action === 'APPROVE' ? 'action-approve' : 'action-reject'">
                  {{ node.action === 'approve' || node.action === 'APPROVE' ? '通过' : '驳回' }}
                </text>
                <text v-else-if="node.status === 'PENDING'" class="timeline-action action-pending">待处理</text>
              </view>
              <text v-if="node.assigneeName" class="timeline-assignee">{{ node.assigneeName }}</text>
              <text v-if="node.completeTime" class="timeline-time">{{ formatDate(node.completeTime, 'YYYY-MM-DD HH:mm') }}</text>
              <text v-if="node.comment" class="timeline-comment">{{ node.comment }}</text>
            </view>
          </view>
        </view>
      </view>

      <!-- 基本信息 -->
      <view class="section-card">
        <view class="section-header">
          <text class="section-icon">&#x1F4CB;</text>
          <text class="section-title">基本信息</text>
        </view>
        <view class="desc-list">
          <view class="desc-item">
            <text class="desc-label">退场编号</text>
            <text class="desc-value">{{ detail.terminationNo || '-' }}</text>
          </view>
          <view class="desc-item">
            <text class="desc-label">合同编号</text>
            <text class="desc-value">{{ detail.contractNo || '-' }}</text>
          </view>
          <view class="desc-item">
            <text class="desc-label">商户名称</text>
            <text class="desc-value">{{ detail.merchantName || '-' }}</text>
          </view>
          <view class="desc-item">
            <text class="desc-label">铺位</text>
            <text class="desc-value">{{ detail.shopName || '-' }}</text>
          </view>
          <view class="desc-item">
            <text class="desc-label">退场类型</text>
            <text class="desc-value">{{ getTypeLabel(detail.terminationType) }}</text>
          </view>
          <view class="desc-item">
            <text class="desc-label">退场日期</text>
            <text class="desc-value">{{ formatDate(detail.exitDate) }}</text>
          </view>
          <view class="desc-item" v-if="detail.reason">
            <text class="desc-label">退场原因</text>
            <text class="desc-value">{{ detail.reason }}</text>
          </view>
        </view>
      </view>

      <!-- 操作按钮 -->
      <view class="action-bar" v-if="showActions">
        <view class="action-btn action-primary" @tap="goSettlement">
          <text>&#x1F4B0; 费用结算</text>
        </view>
        <view v-if="canHandover" class="action-btn action-success" @tap="goHandover">
          <text>&#x1F4E6; 确认交还</text>
        </view>
      </view>

      <view class="bottom-spacer"></view>
    </scroll-view>
  </view>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { getTerminationDetail } from '../api/termination'
import { formatDate } from '@/utils/format'

var loading = ref(true)
var detail = ref(null)
var timeline = ref([])
var scrollHeight = ref(500)
var terminationId = ref(null)

var statusMap = {
  DRAFT: { label: '草稿', type: 'info', icon: '\uD83D\uDCC4' },
  PENDING: { label: '审批中', type: 'warning', icon: '\u23F3' },
  TERMINATING: { label: '退场中', type: 'primary', icon: '\uD83D\uDD04' },
  COMPLETED: { label: '已完成', type: 'success', icon: '\u2705' },
  CANCELLED: { label: '已取消', type: 'danger', icon: '\u274C' }
}

function getStatusLabel(s) { return (statusMap[s] || {}).label || s || '未知' }
function getStatusType(s) { return (statusMap[s] || {}).type || 'info' }
function getStatusIcon(s) { return (statusMap[s] || {}).icon || '\uD83D\uDCC4' }

function getTypeLabel(type) {
  var map = { NORMAL_EXPIRY: '合同到期', EARLY_TERMINATION: '提前退场', BREACH: '违约退场' }
  return map[type] || type || '-'
}

var currentNodeIdx = computed(function() {
  for (var i = 0; i < timeline.value.length; i++) {
    if (!timeline.value[i].action) return i
  }
  return -1
})

var showActions = computed(function() {
  return detail.value && (detail.value.status === 'PENDING' || detail.value.status === 'TERMINATING' || detail.value.status === 'COMPLETED')
})

var canHandover = computed(function() {
  if (!detail.value) return false
  return (detail.value.status === 'PENDING' || detail.value.status === 'TERMINATING') && !detail.value.handoverConfirmed
})

onLoad(function(options) {
  terminationId.value = options.id
})

onMounted(function() {
  var sysInfo = uni.getSystemInfoSync()
  scrollHeight.value = sysInfo.windowHeight
  if (terminationId.value) {
    fetchDetail()
  }
})

async function fetchDetail() {
  loading.value = true
  try {
    var res = await getTerminationDetail(terminationId.value)
    if (res.data) {
      detail.value = res.data.termination || res.data
      timeline.value = res.data.approvalTimeline || []
    }
  } catch (e) {
    uni.showToast({ title: '加载失败', icon: 'none' })
  } finally {
    loading.value = false
  }
}

function goSettlement() {
  uni.navigateTo({ url: '/pagesOperation/termination/settlement?id=' + terminationId.value })
}

function goHandover() {
  uni.navigateTo({ url: '/pagesOperation/termination/handover?id=' + terminationId.value })
}
</script>

<style lang="scss" scoped>
.detail-page {
  min-height: 100vh;
  background: $bg-page;
}

.loading-wrap {
  display: flex; align-items: center; justify-content: center;
  height: 300rpx; font-size: 28rpx; color: $text-muted;
}

.empty-state {
  display: flex; flex-direction: column; align-items: center;
  justify-content: center; padding: 200rpx 0;
}
.empty-icon { font-size: 80rpx; margin-bottom: 16rpx; }
.empty-text { font-size: 28rpx; color: $text-muted; }

/* Status card */
.status-card {
  display: flex; align-items: center; padding: 32rpx;
  margin: 16rpx 32rpx; border-radius: $radius-md;
  background: linear-gradient(135deg, #2B5AED, #5B8DEF); color: #fff;
}
.status-bg-warning { background: linear-gradient(135deg, #F59E0B, #FBBF24); }
.status-bg-success { background: linear-gradient(135deg, #10B981, #34D399); }
.status-bg-danger { background: linear-gradient(135deg, #EF4444, #F87171); }
.status-bg-info { background: linear-gradient(135deg, #6B7280, #9CA3AF); }
.status-bg-primary { background: linear-gradient(135deg, #2B5AED, #5B8DEF); }

.status-icon { font-size: 56rpx; margin-right: 20rpx; }

.status-text-wrap { flex: 1; }
.status-title { display: block; font-size: 32rpx; font-weight: 600; }
.status-desc { display: block; font-size: 24rpx; opacity: 0.85; margin-top: 4rpx; }

/* Section card */
.section-card {
  background: $bg-card; border-radius: $radius-md;
  margin: 16rpx 32rpx; padding: 28rpx; box-shadow: $shadow-card;
}

.section-header {
  display: flex; align-items: center; margin-bottom: 24rpx;
}
.section-icon { font-size: 28rpx; margin-right: 10rpx; }
.section-title { font-size: 30rpx; font-weight: 600; color: $text-primary; }

/* Timeline */
.timeline { padding-left: 8rpx; }

.timeline-item {
  display: flex; position: relative; padding-bottom: 24rpx; padding-left: 36rpx;
}

.timeline-dot {
  position: absolute; left: 0; top: 6rpx;
  width: 16rpx; height: 16rpx; border-radius: 50%;
  background: $border-color; z-index: 1;
}

.timeline-item.done .timeline-dot { background: $color-success; }
.timeline-item.current .timeline-dot { background: $brand-primary; width: 20rpx; height: 20rpx; top: 4rpx; left: -2rpx; }

.timeline-line {
  position: absolute; left: 7rpx; top: 24rpx; bottom: 0;
  width: 2rpx; background: $border-color;
}
.timeline-item.done .timeline-line { background: $color-success; }

.timeline-content { flex: 1; }
.timeline-header { display: flex; align-items: center; gap: 12rpx; margin-bottom: 4rpx; }
.timeline-name { font-size: 26rpx; font-weight: 500; color: $text-primary; }

.timeline-action { font-size: 22rpx; padding: 2rpx 12rpx; border-radius: 4rpx; }
.action-approve { background: #E6FFF5; color: $color-success; }
.action-reject { background: #FFF0F0; color: $color-danger; }
.action-pending { background: #FFF8E6; color: #D49800; }

.timeline-assignee { display: block; font-size: 22rpx; color: $text-secondary; }
.timeline-time { display: block; font-size: 20rpx; color: $text-muted; margin-top: 2rpx; }
.timeline-comment { display: block; font-size: 22rpx; color: $text-secondary; margin-top: 4rpx; font-style: italic; }

/* Description list */
.desc-list {}
.desc-item {
  display: flex; justify-content: space-between; align-items: flex-start;
  padding: 12rpx 0; border-bottom: 1rpx solid $bg-page;
  &:last-child { border-bottom: none; }
}
.desc-label { font-size: 26rpx; color: $text-muted; flex-shrink: 0; width: 160rpx; }
.desc-value { font-size: 26rpx; color: $text-primary; flex: 1; text-align: right; }

/* Action bar */
.action-bar {
  display: flex; gap: 16rpx; padding: 16rpx 32rpx;
}
.action-btn {
  flex: 1; display: flex; align-items: center; justify-content: center;
  padding: 20rpx; border-radius: $radius-md; font-size: 28rpx; font-weight: 500;
  &:active { opacity: 0.8; }
}
.action-primary { background: $brand-primary; color: #fff; }
.action-success { background: $color-success; color: #fff; }

.bottom-spacer { height: 32rpx; }
</style>
