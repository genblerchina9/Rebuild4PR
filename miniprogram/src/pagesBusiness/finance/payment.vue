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

      <!-- 付款凭证记录 -->
      <view class="section-card">
        <text class="section-title">付款凭证</text>
        <view v-if="voucherList.length === 0" class="empty-hint">
          <text>暂无付款凭证</text>
        </view>
        <view v-for="(voucher, idx) in voucherList" :key="idx" class="voucher-item">
          <view class="voucher-left">
            <image
              v-if="voucher.fileUrl"
              :src="resolveImageUrl(voucher.fileUrl)"
              mode="aspectFill"
              class="voucher-thumb"
              @tap="previewImage(voucher.fileUrl)"
            />
            <view class="voucher-info">
              <text class="voucher-amount">¥{{ formatMoney(voucher.paidAmount) }}</text>
              <text class="voucher-date">{{ voucher.paidDate || '-' }}</text>
              <text class="voucher-method">{{ getPaymentMethodLabel(voucher.paymentMethod) }}</text>
            </view>
          </view>
          <view class="voucher-status" :class="'status-' + (voucher.status || 'PENDING').toLowerCase()">
            {{ getVoucherStatusLabel(voucher.status) }}
          </view>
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

      <view :style="{ height: showSubmitButton ? '200rpx' : '48rpx' }"></view>
    </scroll-view>

    <!-- 底部操作按钮 -->
    <view v-if="showSubmitButton && !hasPendingVoucher" class="bottom-action">
      <button
        class="submit-btn"
        :disabled="submitting"
        @tap="handleSubmitVoucher"
      >
        {{ submitting ? '提交中...' : '提交付款凭证' }}
      </button>
    </view>
  </view>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { getPaymentPlansByContract, getMonthlyFeesByBill } from '../api/paymentPlan'
import { getVouchersByPlan, submitVoucher } from '../api/paymentVoucher'
import { formatDate, formatMoney } from '@/utils/format'
import { BASE_URL } from '@/utils/request'

var id = ref('')
var contractId = ref('')
var info = ref({})
var feeItems = ref([])
var voucherList = ref([])
var scrollHeight = ref(500)
var submitting = ref(false)

var statusMap = {
  PENDING: { label: '待收款' },
  CONFIRMED: { label: '已确认' },
  PARTIAL: { label: '部分收款' },
  PAID: { label: '已收款' },
  OVERDUE: { label: '已逾期' }
}

var voucherStatusMap = {
  PENDING: '待审核',
  PROCESSED: '已处理',
  REJECTED: '已驳回'
}

var paymentMethodMap = {
  WECHAT: '微信',
  ALIPAY: '支付宝',
  BANK: '银行转账',
  CASH: '现金',
  MANUAL: '线下支付'
}

function getBillStatusLabel(s) { return (statusMap[s] || {}).label || s || '未知' }
function getVoucherStatusLabel(s) { return voucherStatusMap[s] || s || '未知' }
function getPaymentMethodLabel(m) { return paymentMethodMap[m] || m || '-' }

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

// 是否有待处理的凭证
var hasPendingVoucher = computed(function() {
  for (var i = 0; i < voucherList.value.length; i++) {
    if (voucherList.value[i].status === 'PENDING') {
      return true
    }
  }
  return false
})

// 是否显示提交按钮
var showSubmitButton = computed(function() {
  var allowedStatuses = ['CONFIRMED', 'PENDING', 'PARTIAL', 'OVERDUE']
  var statusOk = allowedStatuses.indexOf(info.value.status) !== -1
  var hasDebt = owedAmount.value > 0
  // 如果有待处理的凭证，显示提示区域但不显示按钮
  return statusOk && hasDebt
})

// 解析图片 URL
function resolveImageUrl(url) {
  if (!url) return ''
  if (url.startsWith('http')) return url
  return BASE_URL + url
}

// 预览图片
function previewImage(url) {
  var fullUrl = resolveImageUrl(url)
  uni.previewImage({
    urls: [fullUrl],
    current: fullUrl
  })
}

onLoad(function(query) {
  id.value = query.id
  contractId.value = query.contractId || ''
})

onMounted(function() {
  var sysInfo = uni.getSystemInfoSync()
  scrollHeight.value = sysInfo.windowHeight
})

// 页面显示时刷新数据
onShow(function() {
  loadDetail()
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
    // 加载费项和凭证
    loadFeeItems()
    loadVouchers()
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

async function loadVouchers() {
  if (!id.value) return
  try {
    var res = await getVouchersByPlan(id.value)
    voucherList.value = res.data || []
  } catch (e) { voucherList.value = [] }
}

async function handleSubmitVoucher() {
  // 如果已有待处理的凭证，不允许重复提交
  if (hasPendingVoucher.value) {
    uni.showToast({ title: '已有待审核的凭证', icon: 'none' })
    return
  }

  uni.navigateTo({
    url: '/pagesBusiness/finance/pay-submit?planId=' + id.value +
         '&billNo=' + encodeURIComponent(info.value.billNo || '') +
         '&planAmount=' + (info.value.planAmount || 0) +
         '&paidAmount=' + (info.value.paidAmount || 0)
  })
}

</script>

<style lang="scss" scoped>
.payment-page { min-height: 100vh; background-color: $bg-page; display: flex; flex-direction: column; }

.payment-scroll { flex: 1; }

// 金额头部
.amount-header {
  padding: 40rpx 32rpx; color: #fff; text-align: center;
  &.header-primary { background: linear-gradient(135deg, #2563EB, #3B82F6); }
  &.header-danger { background: linear-gradient(135deg, #EF4444, #F87171); }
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

// 付款凭证
.voucher-item {
  display: flex; align-items: center; justify-content: space-between; padding: 14rpx 0;
  &:not(:last-child) { border-bottom: 2rpx solid $bg-page; }
}
.voucher-left { display: flex; align-items: center; gap: 16rpx; flex: 1; min-width: 0; }
.voucher-thumb { width: 80rpx; height: 80rpx; border-radius: $radius-sm; flex-shrink: 0; }
.voucher-info { flex: 1; min-width: 0; }
.voucher-amount { font-size: 28rpx; color: $text-primary; font-weight: 600; display: block; }
.voucher-date { font-size: 22rpx; color: $text-muted; display: block; margin-top: 2rpx; }
.voucher-method { font-size: 22rpx; color: $text-secondary; display: block; }
.voucher-status {
  font-size: 22rpx; padding: 6rpx 16rpx; border-radius: 20rpx; flex-shrink: 0;
  &.status-pending { background: #FEF3C7; color: #D97706; }
  &.status-processed { background: #D1FAE5; color: #059669; }
  &.status-rejected { background: #FEE2E2; color: #DC2626; }
}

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

// 底部操作按钮
.bottom-action {
  position: fixed; bottom: 0; left: 0; right: 0; padding: 24rpx 32rpx;
  background: $bg-card; box-shadow: 0 -4rpx 16rpx rgba(0,0,0,0.08);
  safe-area-inset-bottom: constant(safe-area-inset-bottom);
  safe-area-inset-bottom: env(safe-area-inset-bottom);
}
.submit-btn {
  width: 100%; height: 88rpx; background: $brand-primary; color: #fff;
  border-radius: $radius-md; font-size: 28rpx; font-weight: 600;
  border: none; display: flex; align-items: center; justify-content: center;
  &::after { border: none; }
  &[disabled] { opacity: 0.6; }
}
</style>
