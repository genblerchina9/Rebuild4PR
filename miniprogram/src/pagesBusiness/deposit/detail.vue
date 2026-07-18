<template>
  <view class="deposit-detail-page">
    <!-- 橙渐变状态头：大字金额 -->
    <view class="grad-head" :style="{ paddingTop: (statusBarPx + 12) + 'px' }">
      <view class="decor"></view>
      <view class="g-top">
        <view class="g-back" @tap="goBack">
          <AppIcon name="arrowLeft" color="#FFFFFF" :size="40" />
        </view>
        <text class="g-title">保证金详情</text>
        <view class="g-placeholder"></view>
      </view>
      <view class="g-body">
        <view class="g-meta">
          <text class="g-name">{{ detail.feeItemName || detail.depositType || '保证金' }}</text>
          <view :class="['badge', 'badge--' + getStatusBadgeType(detail.status)]">
            <text>{{ getStatusText(detail.status) }}</text>
          </view>
        </view>
        <text class="g-amount">¥{{ formatMoney(detail.balance) }}</text>
        <text class="g-amount-label">可用余额</text>
      </view>
    </view>

    <!-- KPI 条 -->
    <view class="kpi-card">
      <view class="kpi-item">
        <text class="kpi-num kpi-blue">¥{{ formatMoney(detail.totalAmount) }}</text>
        <text class="kpi-lab">保证金总额</text>
      </view>
      <view class="kpi-div"></view>
      <view class="kpi-item">
        <text class="kpi-num kpi-orange">¥{{ formatMoney(detail.deductedAmount) }}</text>
        <text class="kpi-lab">已扣金额</text>
      </view>
      <view class="kpi-div"></view>
      <view class="kpi-item">
        <text class="kpi-num kpi-gray">¥{{ formatMoney(detail.refundedAmount) }}</text>
        <text class="kpi-lab">已退金额</text>
      </view>
    </view>

    <!-- 基本信息 -->
    <view class="sec">
      <view class="sec-head">
        <view class="sec-bar"></view>
        <text class="sec-title">基本信息</text>
      </view>
      <view class="info-card">
        <view class="info-row">
          <text class="info-key">保证金编号</text>
          <text class="info-val">{{ detail.depositNo || '-' }}</text>
        </view>
        <view class="info-row">
          <text class="info-key">商户名称</text>
          <text class="info-val">{{ detail.merchantName || '-' }}</text>
        </view>
        <view class="info-row">
          <text class="info-key">关联合同</text>
          <text class="info-val">{{ detail.contractNo || '-' }}</text>
        </view>
        <view class="info-row" v-if="detail.receiveDate">
          <text class="info-key">收缴日期</text>
          <text class="info-val">{{ detail.receiveDate }}</text>
        </view>
        <view class="info-row" v-if="detail.receiveMethod">
          <text class="info-key">收款方式</text>
          <text class="info-val">{{ getPayMethodText(detail.receiveMethod) }}</text>
        </view>
        <view class="info-row" v-if="detail.receiptNo">
          <text class="info-key">收据号</text>
          <text class="info-val">{{ detail.receiptNo }}</text>
        </view>
        <view class="info-row" v-if="detail.remark">
          <text class="info-key">备注</text>
          <text class="info-val">{{ detail.remark }}</text>
        </view>
      </view>
    </view>

    <!-- 收支明细时间线 -->
    <view class="sec">
      <view class="sec-head">
        <view class="sec-bar"></view>
        <text class="sec-title">收支明细</text>
      </view>
      <view v-if="timelineLoading" class="empty-card">
        <text>加载中...</text>
      </view>
      <view v-else-if="timeline.length === 0" class="empty-card">
        <text>暂无记录</text>
      </view>
      <view v-else class="info-card tl-card">
        <view
          v-for="(item, index) in timeline"
          :key="item.id"
          class="tl-item"
        >
          <view class="tl-left">
            <view :class="['tl-dot', 'tl-dot--' + getRecordTypeColor(item.recordType)]"></view>
            <view v-if="index < timeline.length - 1" class="tl-line"></view>
          </view>
          <view class="tl-content">
            <view class="tl-header">
              <text class="tl-type">{{ getRecordTypeText(item.recordType) }}</text>
              <text :class="['tl-amount', item.recordType === 'REFUND' ? 'amt-minus' : 'amt-plus']">
                {{ item.recordType === 'REFUND' ? '-' : '+' }}¥{{ formatMoney(item.amount) }}
              </text>
            </view>
            <view class="tl-meta">
              <text v-if="item.reasonType">{{ getReasonText(item.reasonType) }}</text>
              <text v-if="item.reason"> · {{ item.reason }}</text>
            </view>
            <view class="tl-meta" v-if="item.approvalStatus">
              <text>审批：{{ getApprovalText(item.approvalStatus) }}</text>
            </view>
            <view class="tl-meta" v-if="item.executeStatus">
              <text>执行：{{ getExecuteText(item.executeStatus) }}</text>
            </view>
            <text class="tl-time">{{ formatTime(item.createTime) }}</text>
          </view>
        </view>
      </view>
    </view>

    <view class="bottom-spacer"></view>
  </view>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getDepositDetail, getDepositTimeline } from '@/api/deposit'
// StatusTag 已用内置 badge 替代

const detail = ref({})
const timeline = ref([])
const timelineLoading = ref(false)

// 状态栏高度（用于渐变头安全区）
const statusBarPx = ref(0)

function formatMoney(val) {
  const n = Number(val) || 0
  return n.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

function formatTime(time) {
  if (!time) return ''
  return time.replace('T', ' ').substring(0, 19)
}

function getStatusTag(status) {
  const map = {
    PENDING: 'warning',
    COLLECTED: 'success',
    DEDUCTING: 'warning',
    REFUNDING: 'warning',
    REFUNDED: 'info',
    CLOSED: 'default'
  }
  return map[status] || 'default'
}

function getStatusText(status) {
  const map = {
    PENDING: '待收',
    COLLECTED: '已收',
    DEDUCTING: '扣款中',
    REFUNDING: '退款中',
    REFUNDED: '已退',
    CLOSED: '已结清'
  }
  return map[status] || status
}

// 状态徽章类型映射（用于橙渐变头白字徽章）
function getStatusBadgeType(status) {
  const map = {
    PENDING: 'warning',
    COLLECTED: 'success',
    DEDUCTING: 'warning',
    REFUNDING: 'warning',
    REFUNDED: 'info',
    CLOSED: 'info'
  }
  return map[status] || 'info'
}

function getPayMethodText(method) {
  const map = {
    BANK_TRANSFER: '银行转账',
    CASH: '现金',
    CHECK: '支票',
    OTHER: '其他'
  }
  return map[method] || method
}

function getRecordTypeText(type) {
  const map = {
    RECEIVE: '收缴',
    DEDUCT: '扣款',
    REFUND: '退款',
    CONVERT: '转换',
    OFFSET: '抵扣'
  }
  return map[type] || type
}

function getRecordTypeColor(type) {
  const map = {
    RECEIVE: 'success',
    DEDUCT: 'warning',
    REFUND: 'danger',
    CONVERT: 'primary',
    OFFSET: 'info'
  }
  return map[type] || 'info'
}

function getReasonText(type) {
  const map = {
    ARREARS: '欠费抵扣',
    BREACH: '违约扣款',
    DAMAGE: '损坏赔偿',
    NORMAL: '正常退款',
    OTHER: '其他'
  }
  return map[type] || type
}

function getApprovalText(status) {
  const map = { PENDING: '待审批', APPROVED: '已通过', REJECTED: '已驳回' }
  return map[status] || status
}

function getExecuteText(status) {
  const map = { PENDING: '待执行', EXECUTED: '已执行', CANCELLED: '已取消' }
  return map[status] || status
}

function goBack() {
  uni.navigateBack()
}

onMounted(() => {
  const sysInfo = uni.getSystemInfoSync()
  statusBarPx.value = sysInfo.statusBarHeight || 0

  const pages = getCurrentPages()
  const currentPage = pages[pages.length - 1]
  const id = currentPage.options?.id

  if (!id) {
    uni.showToast({ title: '参数错误', icon: 'none' })
    return
  }

  getDepositDetail(id).then(res => {
    detail.value = res.data || {}
  }).catch(e => {
    console.error('加载详情失败', e)
    uni.showToast({ title: '加载失败', icon: 'none' })
  })

  timelineLoading.value = true
  getDepositTimeline(id).then(res => {
    timeline.value = res.data || []
  }).catch(e => {
    console.error('加载时间线失败', e)
  }).finally(() => {
    timelineLoading.value = false
  })
})
</script>

<style lang="scss" scoped>
.deposit-detail-page {
  min-height: 100vh;
  background: #F4F6FB;
}

/* 橙渐变状态头 */
.grad-head {
  position: relative;
  background: linear-gradient(160deg, #34D399 0%, #10B981 100%);
  padding-bottom: 56rpx;
  border-radius: 0 0 44rpx 44rpx;
  overflow: hidden;
}
.decor {
  position: absolute;
  top: -120rpx; right: -80rpx;
  width: 320rpx; height: 320rpx;
  background: radial-gradient(circle, rgba(255,255,255,0.18), transparent 70%);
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
  background: rgba(255,255,255,0.28);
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
.g-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16rpx;
}
.g-name {
  font-size: 32rpx;
  font-weight: 700;
  color: #fff;
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.g-amount {
  display: block;
  font-size: 72rpx;
  font-weight: 800;
  color: #fff;
  margin-top: 20rpx;
  line-height: 1;
}
.g-amount-label {
  display: block;
  font-size: 24rpx;
  color: rgba(255,255,255,0.85);
  margin-top: 10rpx;
}

/* 状态徽章 */
.badge {
  display: inline-block;
  padding: 6rpx 20rpx;
  border-radius: 20rpx;
  font-size: 24rpx;
  font-weight: 600;
}
.badge--warning { background: rgba(255,255,255,0.92); color: #FA8C16; }
.badge--success { background: #EAFBEF; color: #33A45E; }
.badge--info { background: rgba(255,255,255,0.28); color: #fff; }

/* KPI 条 */
.kpi-card {
  background: #fff;
  border-radius: 32rpx;
  margin: -32rpx 28rpx 0;
  padding: 32rpx 20rpx;
  display: flex;
  align-items: center;
  box-shadow: 0 12rpx 32rpx rgba(16,185,129,0.14);
  position: relative;
  z-index: 4;
}
.kpi-item {
  flex: 1;
  text-align: center;
}
.kpi-num {
  display: block;
  font-size: 32rpx;
  font-weight: 800;
}
.kpi-blue { color: #3B6FE0; }
.kpi-orange { color: #FA8C16; }
.kpi-gray { color: #6E7585; }
.kpi-lab {
  display: block;
  font-size: 22rpx;
  color: #9AA3B2;
  margin-top: 8rpx;
}
.kpi-div {
  width: 1rpx;
  height: 64rpx;
  background: #F2F4F8;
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
  background: #10B981;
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
  text-align: right;
  flex: 1;
  margin-left: 16rpx;
  font-weight: 500;
}

/* 空卡 */
.empty-card {
  background: #fff;
  border-radius: 32rpx;
  padding: 48rpx 0;
  text-align: center;
  font-size: 26rpx;
  color: #9AA3B2;
  box-shadow: 0 8rpx 28rpx rgba(28,34,48,0.05);
}

/* 时间线卡 */
.tl-card {
  padding: 28rpx;
}
.tl-item {
  display: flex;
  gap: 20rpx;
  padding-bottom: 32rpx;
}
.tl-item:last-child {
  padding-bottom: 0;
}
.tl-left {
  display: flex;
  flex-direction: column;
  align-items: center;
  flex-shrink: 0;
}
.tl-dot {
  width: 16rpx;
  height: 16rpx;
  border-radius: 50%;
  flex-shrink: 0;
  margin-top: 8rpx;
}
.tl-dot--success { background: #33A45E; }
.tl-dot--warning { background: #FA8C16; }
.tl-dot--danger { background: #F5483B; }
.tl-dot--primary { background: #3B6FE0; }
.tl-dot--info { background: #B8BFCC; }
.tl-line {
  width: 2rpx;
  flex: 1;
  background: #E5E8EE;
  margin-top: 10rpx;
  min-height: 24rpx;
}
.tl-content {
  flex: 1;
  min-width: 0;
}
.tl-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8rpx;
}
.tl-type {
  font-size: 28rpx;
  font-weight: 600;
  color: #1A1F36;
}
.tl-amount {
  font-size: 28rpx;
  font-weight: 700;
}
.amt-plus { color: #33A45E; }
.amt-minus { color: #F5483B; }
.tl-meta {
  font-size: 24rpx;
  color: #5A6273;
  margin-bottom: 4rpx;
}
.tl-time {
  display: block;
  font-size: 22rpx;
  color: #B8BFCC;
  margin-top: 8rpx;
}

/* 底部间距 */
.bottom-spacer {
  height: 60rpx;
}
</style>
