<template>
  <view class="deposit-detail-page">
    <!-- 顶部摘要 -->
    <view class="summary-card">
      <view class="summary-header">
        <text class="summary-title">{{ detail.feeItemName || detail.depositType || '保证金' }}</text>
        <StatusTag :status="getStatusTag(detail.status)" :text="getStatusText(detail.status)" />
      </view>
      <view class="summary-balance">
        <text class="summary-balance__label">可用余额</text>
        <text class="summary-balance__value">¥{{ formatMoney(detail.balance) }}</text>
      </view>
      <view class="summary-amounts">
        <view class="summary-amount-item">
          <text class="amount-label">保证金总额</text>
          <text class="amount-value">¥{{ formatMoney(detail.totalAmount) }}</text>
        </view>
        <view class="summary-amount-item">
          <text class="amount-label">已扣金额</text>
          <text class="amount-value amount-value--warning">-¥{{ formatMoney(detail.deductedAmount) }}</text>
        </view>
        <view class="summary-amount-item">
          <text class="amount-label">已退金额</text>
          <text class="amount-value amount-value--info">-¥{{ formatMoney(detail.refundedAmount) }}</text>
        </view>
      </view>
    </view>

    <!-- 基本信息 -->
    <view class="info-card">
      <view class="info-title">基本信息</view>
      <view class="info-grid">
        <view class="info-row">
          <text class="info-label">保证金编号</text>
          <text class="info-value">{{ detail.depositNo || '-' }}</text>
        </view>
        <view class="info-row">
          <text class="info-label">商户名称</text>
          <text class="info-value">{{ detail.merchantName || '-' }}</text>
        </view>
        <view class="info-row">
          <text class="info-label">关联合同</text>
          <text class="info-value">{{ detail.contractNo || '-' }}</text>
        </view>
        <view class="info-row" v-if="detail.receiveDate">
          <text class="info-label">收缴日期</text>
          <text class="info-value">{{ detail.receiveDate }}</text>
        </view>
        <view class="info-row" v-if="detail.receiveMethod">
          <text class="info-label">收款方式</text>
          <text class="info-value">{{ getPayMethodText(detail.receiveMethod) }}</text>
        </view>
        <view class="info-row" v-if="detail.receiptNo">
          <text class="info-label">收据号</text>
          <text class="info-value">{{ detail.receiptNo }}</text>
        </view>
        <view class="info-row" v-if="detail.remark">
          <text class="info-label">备注</text>
          <text class="info-value">{{ detail.remark }}</text>
        </view>
      </view>
    </view>

    <!-- 收支明细 -->
    <view class="timeline-card">
      <view class="timeline-title">收支明细</view>
      <view v-if="timelineLoading" class="timeline-loading">
        <text>加载中...</text>
      </view>
      <view v-else-if="timeline.length === 0" class="timeline-empty">
        <text>暂无记录</text>
      </view>
      <view v-else class="timeline-list">
        <view
          v-for="(item, index) in timeline"
          :key="item.id"
          class="timeline-item"
        >
          <!-- 时间线连接线 -->
          <view class="timeline-line">
            <view :class="['timeline-dot', 'timeline-dot--' + getRecordTypeColor(item.recordType)]"></view>
            <view v-if="index < timeline.length - 1" class="timeline-connector"></view>
          </view>
          <!-- 内容 -->
          <view class="timeline-content">
            <view class="timeline-header">
              <text class="timeline-type">{{ getRecordTypeText(item.recordType) }}</text>
              <text :class="['timeline-amount', item.recordType === 'REFUND' ? 'timeline-amount--minus' : 'timeline-amount--plus']">
                {{ item.recordType === 'REFUND' ? '-' : '+' }}¥{{ formatMoney(item.amount) }}
              </text>
            </view>
            <view class="timeline-meta">
              <text v-if="item.reasonType">{{ getReasonText(item.reasonType) }}</text>
              <text v-if="item.reason"> · {{ item.reason }}</text>
            </view>
            <view class="timeline-meta" v-if="item.approvalStatus">
              <text>审批：{{ getApprovalText(item.approvalStatus) }}</text>
            </view>
            <view class="timeline-meta" v-if="item.executeStatus">
              <text>执行：{{ getExecuteText(item.executeStatus) }}</text>
            </view>
            <view class="timeline-time">{{ formatTime(item.createTime) }}</view>
          </view>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getDepositDetail, getDepositTimeline } from '@/api/deposit'
import StatusTag from '@/components/StatusTag/index.vue'

const detail = ref({})
const timeline = ref([])
const timelineLoading = ref(false)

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

onMounted(() => {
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
  background: $bg-page;
  padding: 24rpx 24rpx 48rpx;
}

.summary-card {
  background: linear-gradient(135deg, #155DFC 0%, #193CB8 100%);
  border-radius: 24rpx;
  padding: 32rpx;
  margin-bottom: 24rpx;
  box-shadow: 0 4rpx 16rpx rgba(21, 93, 252, 0.3);
}

.summary-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20rpx;
}

.summary-title {
  font-size: 30rpx;
  font-weight: 600;
  color: #FFFFFF;
}

.summary-balance {
  margin-bottom: 20rpx;

  &__label {
    display: block;
    font-size: 24rpx;
    color: rgba(255, 255, 255, 0.7);
    margin-bottom: 4rpx;
  }

  &__value {
    font-size: 52rpx;
    font-weight: bold;
    color: #FFFFFF;
  }
}

.summary-amounts {
  display: flex;
  gap: 24rpx;
  border-top: 1rpx solid rgba(255, 255, 255, 0.15);
  padding-top: 16rpx;
}

.summary-amount-item {
  flex: 1;
  text-align: center;

  .amount-label {
    display: block;
    font-size: 20rpx;
    color: rgba(255, 255, 255, 0.65);
    margin-bottom: 4rpx;
  }

  .amount-value {
    font-size: 26rpx;
    font-weight: 600;
    color: #FFFFFF;

    &--warning {
      color: #FFD580;
    }

    &--info {
      color: rgba(255, 255, 255, 0.7);
    }
  }
}

.info-card,
.timeline-card {
  background: #FFFFFF;
  border-radius: 20rpx;
  padding: 28rpx;
  margin-bottom: 24rpx;
  box-shadow: 0 2rpx 8rpx rgba(0, 0, 0, 0.06);
}

.info-title,
.timeline-title {
  font-size: 30rpx;
  font-weight: 600;
  color: $text-primary;
  margin-bottom: 20rpx;
}

.info-grid {
  display: flex;
  flex-direction: column;
  gap: 16rpx;
}

.info-row {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  font-size: 26rpx;

  .info-label {
    color: $text-muted;
    flex-shrink: 0;
    width: 160rpx;
  }

  .info-value {
    color: $text-primary;
    text-align: right;
    flex: 1;
    margin-left: 16rpx;
  }
}

.timeline-loading,
.timeline-empty {
  display: flex;
  justify-content: center;
  padding: 40rpx 0;
  font-size: 26rpx;
  color: $text-muted;
}

.timeline-list {
  display: flex;
  flex-direction: column;
}

.timeline-item {
  display: flex;
  gap: 20rpx;
}

.timeline-line {
  display: flex;
  flex-direction: column;
  align-items: center;
  flex-shrink: 0;
}

.timeline-dot {
  width: 16rpx;
  height: 16rpx;
  border-radius: 50%;
  flex-shrink: 0;
  margin-top: 6rpx;

  &--success { background: $color-success; }
  &--warning { background: $color-warning; }
  &--danger { background: $color-danger; }
  &--primary { background: $brand-primary; }
  &--info { background: $text-muted; }
}

.timeline-connector {
  width: 2rpx;
  flex: 1;
  background: #E5E7EB;
  min-height: 24rpx;
}

.timeline-content {
  flex: 1;
  padding-bottom: 32rpx;
}

.timeline-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8rpx;
}

.timeline-type {
  font-size: 28rpx;
  font-weight: 600;
  color: $text-primary;
}

.timeline-amount {
  font-size: 28rpx;
  font-weight: bold;

  &--plus {
    color: $color-success;
  }

  &--minus {
    color: $color-danger;
  }
}

.timeline-meta {
  font-size: 24rpx;
  color: $text-secondary;
  margin-bottom: 4rpx;
}

.timeline-time {
  font-size: 22rpx;
  color: $text-muted;
  margin-top: 6rpx;
}
</style>
