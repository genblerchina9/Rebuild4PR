<template>
  <view class="detail-page">
    <!-- 加载中 -->
    <view v-if="loading" class="page-loading">
      <view class="loading-spinner"></view>
      <text class="loading-text">加载中...</text>
    </view>

    <view v-else-if="!detail" class="page-empty">
      <AppIcon name="emptyData" color="#C7C7CC" :size="80" />
      <text class="empty-text">退场记录不存在</text>
    </view>

    <template v-else>
      <!-- 蓝渐变状态头 -->
      <view class="grad-head" :style="{ paddingTop: (statusBarPx + 12) + 'px' }">
        <view class="decor"></view>
        <view class="g-top">
          <view class="g-back" @tap="goBack">
            <AppIcon name="arrowLeft" color="#FFFFFF" :size="40" />
          </view>
          <text class="g-title">退场详情</text>
          <view class="g-placeholder"></view>
        </view>
        <view class="g-body">
          <text class="g-name">{{ detail.merchantName || '退场详情' }}</text>
          <view class="g-meta">
            <view :class="['badge', 'badge--' + getStatusType(detail.status)]">
              <text>{{ getStatusLabel(detail.status) }}</text>
            </view>
            <text v-if="detail.terminationNo" class="g-sub">{{ detail.terminationNo }}</text>
          </view>
        </view>
      </view>

      <scroll-view scroll-y class="detail-scroll" :style="{ height: scrollHeight + 'px' }">
        <!-- 基本信息 -->
        <view class="sec">
          <view class="sec-head">
            <view class="sec-bar"></view>
            <text class="sec-title">基本信息</text>
          </view>
          <view class="info-card">
            <view class="info-row">
              <text class="info-key">退场编号</text>
              <text class="info-val">{{ detail.terminationNo || '-' }}</text>
            </view>
            <view class="info-row">
              <text class="info-key">合同编号</text>
              <text class="info-val">{{ detail.contractNo || '-' }}</text>
            </view>
            <view class="info-row">
              <text class="info-key">商户名称</text>
              <text class="info-val">{{ detail.merchantName || '-' }}</text>
            </view>
            <view class="info-row">
              <text class="info-key">铺位</text>
              <text class="info-val">{{ detail.shopName || '-' }}</text>
            </view>
            <view class="info-row">
              <text class="info-key">退场类型</text>
              <text class="info-val">{{ getTypeLabel(detail.terminationType) }}</text>
            </view>
            <view class="info-row">
              <text class="info-key">退场日期</text>
              <text class="info-val">{{ formatDate(detail.exitDate) }}</text>
            </view>
            <view class="info-row" v-if="detail.reason">
              <text class="info-key">退场原因</text>
              <text class="info-val">{{ detail.reason }}</text>
            </view>
          </view>
        </view>

        <!-- 审批时间线 -->
        <view v-if="timeline.length > 0" class="sec">
          <view class="sec-head">
            <view class="sec-bar"></view>
            <text class="sec-title">审批进度</text>
          </view>
          <view class="info-card tl-card">
            <view
              v-for="(node, idx) in timeline"
              :key="idx"
              class="tl-item"
              :class="{ done: node.action, current: !node.action && idx === currentNodeIdx }"
            >
              <view class="tl-left">
                <view class="tl-dot"></view>
                <view v-if="idx < timeline.length - 1" class="tl-line"></view>
              </view>
              <view class="tl-content">
                <view class="tl-header">
                  <text class="tl-name">{{ node.nodeName }}</text>
                  <text v-if="node.action" :class="['tl-action', (node.action === 'approve' || node.action === 'APPROVE') ? 'act-approve' : 'act-reject']">
                    {{ (node.action === 'approve' || node.action === 'APPROVE') ? '通过' : '驳回' }}
                  </text>
                  <text v-else-if="node.status === 'PENDING'" class="tl-action act-pending">待处理</text>
                </view>
                <text v-if="node.assigneeName" class="tl-assignee">{{ node.assigneeName }}</text>
                <text v-if="node.completeTime" class="tl-time">{{ formatDate(node.completeTime, 'YYYY-MM-DD HH:mm') }}</text>
                <text v-if="node.comment" class="tl-comment">{{ node.comment }}</text>
              </view>
            </view>
          </view>
        </view>

        <!-- 操作按钮 -->
        <view v-if="showActions" class="inline-actions">
          <view class="action-btn btn-outline" @tap="goSettlement">
            <AppIcon name="finance" color="#2563EB" :size="32" />
            <text>费用结算</text>
          </view>
          <view v-if="canHandover" class="action-btn btn-primary" @tap="goHandover">
            <AppIcon name="shop" color="#FFFFFF" :size="32" />
            <text>确认交还</text>
          </view>
        </view>

        <view class="bottom-spacer"></view>
      </scroll-view>
    </template>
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

// 状态栏高度
var statusBarPx = ref(0)

var statusMap = {
  DRAFT: { label: '草稿', type: 'info', icon: 'file' },
  PENDING: { label: '审批中', type: 'warning', icon: 'hourglass' },
  TERMINATING: { label: '退场中', type: 'primary', icon: 'reload' },
  COMPLETED: { label: '已完成', type: 'success', icon: 'check' },
  CANCELLED: { label: '已取消', type: 'danger', icon: 'close' }
}

function getStatusLabel(s) { return (statusMap[s] || {}).label || s || '未知' }
function getStatusType(s) { return (statusMap[s] || {}).type || 'info' }
function getStatusIcon(s) { return (statusMap[s] || {}).icon || 'file' }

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

function goBack() {
  uni.navigateBack()
}

onLoad(function(options) {
  terminationId.value = options.id
})

onMounted(function() {
  var sysInfo = uni.getSystemInfoSync()
  statusBarPx.value = sysInfo.statusBarHeight || 0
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
  background: #F4F6FB;
}

/* 加载/空 */
.page-loading {
  height: 100vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 16rpx;
}
.loading-spinner {
  width: 56rpx; height: 56rpx;
  border: 4rpx solid #E5E8EE;
  border-top-color: #3B6FE0;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}
@keyframes spin { to { transform: rotate(360deg); } }
.loading-text {
  font-size: 26rpx;
  color: #9AA3B2;
}
.page-empty {
  height: 100vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 16rpx;
}
.empty-icon {
  font-size: 80rpx;
  color: #FA8C16;
}
.empty-text {
  font-size: 28rpx;
  color: #9AA3B2;
}

/* 蓝渐变状态头 */
.grad-head {
  position: relative;
  background: linear-gradient(160deg, #5B8DEF 0%, #3B6FE0 55%, #2F5BC9 100%);
  padding-bottom: 48rpx;
  border-radius: 0 0 44rpx 44rpx;
  overflow: hidden;
}
.decor {
  position: absolute;
  top: -120rpx; right: -80rpx;
  width: 320rpx; height: 320rpx;
  background: radial-gradient(circle, rgba(255,255,255,0.16), transparent 70%);
  border-radius: 50%;
}
.g-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 24rpx 28rpx;
  position: relative;
  z-index: 2;
}
.g-back {
  width: 64rpx; height: 64rpx;
  border-radius: 50%;
  background: rgba(255,255,255,0.22);
  display: flex;
  align-items: center;
  justify-content: center;
}
.g-back-icon {
  font-size: 44rpx;
  color: #fff;
  font-weight: 300;
  line-height: 1;
  margin-top: -4rpx;
}
.g-title {
  font-size: 32rpx;
  font-weight: 700;
  color: #fff;
}
.g-placeholder {
  width: 64rpx;
}
.g-body {
  padding: 0 36rpx;
  position: relative;
  z-index: 2;
}
.g-name {
  display: block;
  font-size: 40rpx;
  font-weight: 800;
  color: #fff;
  line-height: 1.3;
}
.g-meta {
  display: flex;
  align-items: center;
  gap: 16rpx;
  margin-top: 16rpx;
}
.g-sub {
  font-size: 24rpx;
  color: rgba(255,255,255,0.85);
}

/* 状态徽章 */
.badge {
  display: inline-block;
  padding: 6rpx 20rpx;
  border-radius: 20rpx;
  font-size: 24rpx;
  font-weight: 600;
}
.badge--warning { background: #FFF1E0; color: #FA8C16; }
.badge--success { background: #EAFBEF; color: #33A45E; }
.badge--danger { background: #FFEEEE; color: #F5483B; }
.badge--info { background: rgba(255,255,255,0.28); color: #fff; }
.badge--primary { background: rgba(255,255,255,0.28); color: #fff; }

/* 滚动 */
.detail-scroll {
  flex: 1;
}

/* 区块 */
.sec {
  margin: 28rpx 28rpx 0;
}
.sec-head {
  display: flex;
  align-items: center;
  margin-bottom: 16rpx;
}
.sec-bar {
  width: 8rpx; height: 30rpx;
  background: #3B6FE0;
  border-radius: 6rpx;
  margin-right: 14rpx;
}
.sec-title {
  font-size: 32rpx;
  font-weight: 700;
  color: #1A1F36;
}

/* 信息卡 */
.info-card {
  background: #fff;
  border-radius: 32rpx;
  padding: 8rpx 28rpx;
  box-shadow: 0 8rpx 28rpx rgba(28,34,48,0.05);
}
.info-row {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  padding: 24rpx 0;
  font-size: 28rpx;
}
.info-row:not(:last-child) {
  border-bottom: 1rpx solid #F6F7F9;
}
.info-key {
  color: #9AA3B2;
  width: 168rpx;
  flex-shrink: 0;
  font-size: 28rpx;
}
.info-val {
  color: #1A1F36;
  flex: 1;
  text-align: right;
  font-weight: 500;
}

/* 时间线卡 */
.tl-card {
  padding: 28rpx;
}
.tl-item {
  display: flex;
  position: relative;
  padding-bottom: 32rpx;
  padding-left: 36rpx;
}
.tl-item:last-child {
  padding-bottom: 0;
}
.tl-left {
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  width: 36rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
}
.tl-dot {
  width: 16rpx;
  height: 16rpx;
  border-radius: 50%;
  background: #E5E8EE;
  margin-top: 6rpx;
  flex-shrink: 0;
  z-index: 1;
}
.tl-item.done .tl-dot {
  background: #33A45E;
}
.tl-item.current .tl-dot {
  background: #3B6FE0;
  width: 22rpx;
  height: 22rpx;
  margin-top: 3rpx;
}
.tl-line {
  width: 2rpx;
  flex: 1;
  background: #E5E8EE;
  margin-top: 6rpx;
  min-height: 20rpx;
}
.tl-item.done .tl-line {
  background: #C6E7D2;
}
.tl-content {
  flex: 1;
  min-width: 0;
}
.tl-header {
  display: flex;
  align-items: center;
  gap: 12rpx;
  margin-bottom: 4rpx;
}
.tl-name {
  font-size: 28rpx;
  font-weight: 600;
  color: #1A1F36;
}
.tl-action {
  font-size: 22rpx;
  padding: 4rpx 14rpx;
  border-radius: 12rpx;
}
.act-approve { background: #EAFBEF; color: #33A45E; }
.act-reject { background: #FFEEEE; color: #F5483B; }
.act-pending { background: #FFF1E0; color: #FA8C16; }
.tl-assignee {
  display: block;
  font-size: 24rpx;
  color: #5A6273;
  margin-top: 6rpx;
}
.tl-time {
  display: block;
  font-size: 22rpx;
  color: #B8BFCC;
  margin-top: 4rpx;
}
.tl-comment {
  display: block;
  font-size: 24rpx;
  color: #5A6273;
  margin-top: 8rpx;
  padding: 12rpx 16rpx;
  background: #F6F7F9;
  border-radius: 12rpx;
  line-height: 1.5;
}

/* 内联操作（滚动区内） */
.inline-actions {
  display: flex;
  gap: 18rpx;
  padding: 28rpx 28rpx 0;
}
.action-btn {
  flex: 1;
  height: 92rpx;
  border-radius: 14rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10rpx;
  font-size: 28rpx;
  font-weight: 600;
}
.action-btn:active {
  opacity: 0.85;
}
.btn-primary {
  background: linear-gradient(135deg, #5B8DEF, #3B6FE0);
  color: #fff;
  flex: 2;
  box-shadow: 0 8rpx 20rpx rgba(59,111,224,0.28);
}
.btn-outline {
  background: #fff;
  color: #3B6FE0;
  border: 2rpx solid #3B6FE0;
  box-sizing: border-box;
  box-shadow: 0 8rpx 28rpx rgba(28,34,48,0.05);
}

/* 底部间距 */
.bottom-spacer {
  height: 48rpx;
}
</style>
