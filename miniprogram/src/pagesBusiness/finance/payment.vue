<template>
  <view class="payment-page">
    <scroll-view scroll-y class="payment-scroll" :style="{ height: scrollHeight + 'px' }">
      <!-- 金额头部 -->
      <view class="amount-header" :class="isOverdue ? 'header-danger' : 'header-primary'">
        <text class="amount-label">应收金额</text>
        <text class="amount-value">¥{{ formatMoney(info.planAmount) }}</text>
        <view class="amount-row">
          <view class="amount-col">
            <text class="col-num">¥{{ formatMoney(info.paidAmount) }}</text>
            <text class="col-label">已收</text>
          </view>
          <view class="amount-divider"></view>
          <view class="amount-col">
            <text class="col-num">¥{{ formatMoney(owedAmount) }}</text>
            <text class="col-label">欠款</text>
          </view>
          <view class="amount-divider"></view>
          <view class="amount-col">
            <text class="col-num">{{ getBillStatusLabel(info.status) }}</text>
            <text class="col-label">状态</text>
          </view>
        </view>
      </view>

      <!-- 基本信息 -->
      <view class="section-card">
        <text class="section-title">基本信息</text>
        <view class="info-list">
          <view class="info-row">
            <text class="info-label">商户名称</text>
            <text class="info-value">{{ info.merchantName || '-' }}</text>
          </view>
          <view class="info-row">
            <text class="info-label">合同编号</text>
            <text class="info-value">{{ info.contractNo || '-' }}</text>
          </view>
          <view class="info-row">
            <text class="info-label">账单周期</text>
            <text class="info-value">{{ formatDate(info.periodStart) }} ~ {{ formatDate(info.periodEnd) }}</text>
          </view>
          <view class="info-row">
            <text class="info-label">账单编号</text>
            <text class="info-value">{{ info.billNo || '-' }}</text>
          </view>
          <view class="info-row">
            <text class="info-label">到期日期</text>
            <text class="info-value" :class="{ 'text-danger': isOverdue }">{{ formatDate(info.dueDate) }}</text>
          </view>
          <view class="info-row">
            <text class="info-label">创建日期</text>
            <text class="info-value">{{ formatDate(info.createTime) }}</text>
          </view>
        </view>
      </view>

      <!-- 费项明细 -->
      <view class="section-card">
        <text class="section-title">费项明细</text>
        <view v-if="feeItems.length === 0" class="empty-hint">
          <text>暂无费项</text>
        </view>
        <view v-for="(fee, idx) in feeItems" :key="idx" class="fee-row">
          <view class="fee-left">
            <text class="fee-name">{{ fee.feeItemName || '-' }}</text>
            <text class="fee-period">{{ fee.yearMonth || '' }}</text>
          </view>
          <text class="fee-amount">¥{{ formatMoney(fee.actualAmount) }}</text>
        </view>
        <view v-if="feeItems.length > 0" class="fee-summary">
          <text class="fee-summary-label">费项合计</text>
          <text class="fee-summary-amount">¥{{ formatMoney(feeTotal) }}</text>
        </view>
      </view>

      <!-- 收款记录 -->
      <view class="section-card">
        <text class="section-title">收款记录</text>
        <view v-if="!info.paymentRecords || info.paymentRecords.length === 0" class="empty-hint">
          <text>暂无收款记录</text>
        </view>
        <view v-for="(record, idx) in (info.paymentRecords || [])" :key="idx" class="record-item">
          <view class="record-left">
            <view class="record-dot"></view>
            <view class="record-info">
              <text class="record-amount">¥{{ formatMoney(record.amount) }}</text>
              <text class="record-time">{{ formatDate(record.payTime || record.createTime) }}</text>
            </view>
          </view>
          <text class="record-method">{{ record.paymentMethod || '-' }}</text>
        </view>
      </view>

      <view style="height: 48rpx;"></view>
    </scroll-view>
  </view>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { getPaymentPlansByContract, getMonthlyFeesByBill } from '../api/paymentPlan'
import { formatDate, formatMoney } from '@/utils/format'

var id = ref('')
var contractId = ref('')
var info = ref({})
var feeItems = ref([])
var scrollHeight = ref(500)

var statusMap = {
  PENDING: { label: '待收款' },
  CONFIRMED: { label: '已确认' },
  PARTIAL: { label: '部分收款' },
  PAID: { label: '已收款' },
  OVERDUE: { label: '已逾期' }
}

function getBillStatusLabel(s) { return (statusMap[s] || {}).label || s || '未知' }

var owedAmount = computed(function() {
  return Math.max(0, (Number(info.value.planAmount) || 0) - (Number(info.value.paidAmount) || 0))
})

var isOverdue = computed(function() {
  if (!info.value.dueDate) return false
  return info.value.status === 'OVERDUE' || (info.value.status !== 'PAID' && new Date(info.value.dueDate).getTime() < Date.now())
})

var feeTotal = computed(function() {
  var total = 0
  for (var i = 0; i < feeItems.value.length; i++) {
    total += Number(feeItems.value[i].actualAmount) || 0
  }
  return total
})

onLoad(function(query) {
  id.value = query.id
  contractId.value = query.contractId || ''
  loadDetail()
})

onMounted(function() {
  var sysInfo = uni.getSystemInfoSync()
  scrollHeight.value = sysInfo.windowHeight
})

async function loadDetail() {
  if (!contractId.value && !id.value) return
  try {
    // 通过contractId获取该合同的所有账单，然后匹配当前账单id
    var cid = contractId.value || id.value
    var res = await getPaymentPlansByContract(cid)
    var data = res.data
    if (Array.isArray(data) && data.length > 0) {
      // 如果有具体的planId，找到对应的账单
      if (id.value) {
        var found = null
        for (var i = 0; i < data.length; i++) {
          if (String(data[i].id) === String(id.value)) {
            found = data[i]
            break
          }
        }
        info.value = found || data[0]
      } else {
        info.value = data[0]
      }
    } else if (data && !Array.isArray(data)) {
      info.value = data
    }
    // 加载费项
    loadFeeItems()
  } catch (e) {
    uni.showToast({ title: '加载失败', icon: 'none' })
  }
}

async function loadFeeItems() {
  if (!id.value) return
  try {
    var res = await getMonthlyFeesByBill(id.value)
    feeItems.value = res.data || []
  } catch (e) { feeItems.value = [] }
}

</script>

<style lang="scss" scoped>
.payment-page { min-height: 100vh; background-color: $bg-page; display: flex; flex-direction: column; }

.payment-scroll { flex: 1; }

// 金额头部
.amount-header {
  padding: 40rpx 32rpx; color: #fff; text-align: center;
  &.header-primary { background: linear-gradient(135deg, #2B5AED, #5B8DEF); }
  &.header-danger { background: linear-gradient(135deg, #FF4757, #FF6B81); }
}
.amount-label { display: block; font-size: 24rpx; opacity: 0.85; }
.amount-value { display: block; font-size: 56rpx; font-weight: 700; margin: 12rpx 0 24rpx; }
.amount-row { display: flex; align-items: center; justify-content: center; }
.amount-col { flex: 1; text-align: center; }
.col-num { display: block; font-size: 28rpx; font-weight: 600; }
.col-label { display: block; font-size: 22rpx; opacity: 0.75; margin-top: 4rpx; }
.amount-divider { width: 2rpx; height: 48rpx; background: rgba(255,255,255,0.3); }

// 卡片
.section-card {
  background: $bg-card; margin: 16rpx 32rpx; border-radius: $radius-md;
  padding: 28rpx; box-shadow: $shadow-card;
}
.section-title { font-size: 28rpx; font-weight: 600; color: $text-primary; display: block; margin-bottom: 16rpx; }

.info-list {}
.info-row {
  display: flex; justify-content: space-between; padding: 12rpx 0;
  &:not(:last-child) { border-bottom: 2rpx solid $bg-page; }
}
.info-label { font-size: 26rpx; color: $text-secondary; }
.info-value { font-size: 26rpx; color: $text-primary; font-weight: 500; }
.text-danger { color: $color-danger !important; }

.empty-hint { padding: 32rpx 0; text-align: center; font-size: 24rpx; color: $text-muted; }

// 费项
.fee-row {
  display: flex; align-items: center; justify-content: space-between; padding: 14rpx 0;
  &:not(:last-child) { border-bottom: 2rpx solid $bg-page; }
}
.fee-left { flex: 1; min-width: 0; }
.fee-name { font-size: 26rpx; color: $text-primary; display: block; }
.fee-period { font-size: 22rpx; color: $text-muted; display: block; margin-top: 2rpx; }
.fee-amount { font-size: 26rpx; color: $text-primary; font-weight: 600; flex-shrink: 0; }

.fee-summary {
  display: flex; justify-content: space-between; padding-top: 16rpx; margin-top: 8rpx;
  border-top: 2rpx solid $border-color;
}
.fee-summary-label { font-size: 26rpx; color: $text-primary; font-weight: 600; }
.fee-summary-amount { font-size: 28rpx; color: $color-danger; font-weight: 700; }

// 收款记录
.record-item {
  display: flex; align-items: center; justify-content: space-between; padding: 14rpx 0;
  &:not(:last-child) { border-bottom: 2rpx solid $bg-page; }
}
.record-left { display: flex; align-items: center; gap: 12rpx; }
.record-dot { width: 12rpx; height: 12rpx; border-radius: 50%; background: $color-success; flex-shrink: 0; }
.record-info {}
.record-amount { font-size: 26rpx; color: $color-success; font-weight: 600; display: block; }
.record-time { font-size: 22rpx; color: $text-muted; display: block; margin-top: 2rpx; }
.record-method { font-size: 24rpx; color: $text-secondary; flex-shrink: 0; }
</style>
