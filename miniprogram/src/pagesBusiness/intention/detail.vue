<template>
  <view class="detail-page">
    <!-- 加载状态 -->
    <view v-if="loading" class="loading-wrapper">
      <view class="loading-spinner"></view>
      <text class="loading-text">加载中...</text>
    </view>

    <!-- 内容 -->
    <scroll-view v-else scroll-y class="detail-scroll">
      <!-- 品牌信息头部 -->
      <view class="brand-header">
        <view class="brand-avatar-lg">
          <text>{{ (detail.brandName || '?').charAt(0) }}</text>
        </view>
        <view class="brand-info">
          <text class="brand-name">{{ detail.brandName || '未知品牌' }}</text>
          <text class="intention-no">{{ detail.intentionNo || '' }}</text>
        </view>
        <view class="status-badge" :class="'status-' + getStatusType(detail.intentionStatus)">
          <text>{{ getStatusLabel(detail.intentionStatus) }}</text>
        </view>
      </view>

      <!-- 基本信息 -->
      <view class="section-title"><text>基本信息</text></view>
      <view class="info-card">
        <view class="info-row">
          <text class="info-key">商户名称</text>
          <text class="info-val">{{ detail.merchantName || '-' }}</text>
        </view>
        <view class="info-row">
          <text class="info-key">目标铺位</text>
          <text class="info-val">{{ detail.assetName || '待分配' }}</text>
        </view>
        <view class="info-row">
          <text class="info-key">签约公司</text>
          <text class="info-val">{{ detail.signCompany || '-' }}</text>
        </view>
        <view class="info-row">
          <text class="info-key">优先级</text>
          <view class="info-val">
            <view class="priority" :class="'priority-' + (detail.priorityLevel || 'MEDIUM').toLowerCase()">
              <view class="priority-dot"></view>
              <text>{{ getPriorityLabel(detail.priorityLevel) }}</text>
            </view>
          </view>
        </view>
        <view class="info-row">
          <text class="info-key">意向日期</text>
          <text class="info-val">{{ formatDate(detail.intentionDate) }}</text>
        </view>
        <view class="info-row">
          <text class="info-key">到期日期</text>
          <text class="info-val" :class="{ 'text-danger': isExpiring }">{{ formatDate(detail.expiryDate) }}</text>
        </view>
      </view>

      <!-- 租赁条件 -->
      <view class="section-title"><text>租赁条件</text></view>
      <view class="info-card">
        <view class="info-row">
          <text class="info-key">拟定面积</text>
          <text class="info-val">{{ detail.proposedArea ? detail.proposedArea + ' ㎡' : '-' }}</text>
        </view>
        <view class="info-row">
          <text class="info-key">拟定租金</text>
          <text class="info-val">{{ detail.proposedRent ? formatMoney(detail.proposedRent) + ' 元/月' : '-' }}</text>
        </view>
        <view class="info-row">
          <text class="info-key">租期</text>
          <text class="info-val">{{ formatDate(detail.proposedStartDate) }} ~ {{ formatDate(detail.proposedEndDate) }}</text>
        </view>
        <view class="info-row">
          <text class="info-key">免租期</text>
          <text class="info-val">{{ detail.rentFreePeriod ? detail.rentFreePeriod + ' 个月' : '-' }}</text>
        </view>
        <view class="info-row">
          <text class="info-key">付款方式</text>
          <text class="info-val">{{ getPaymentMethodLabel(detail.paymentMethod) }}</text>
        </view>
        <view v-if="detail.managementFee" class="info-row">
          <text class="info-key">物管费</text>
          <text class="info-val">{{ formatMoney(detail.managementFee) }} 元/月</text>
        </view>
        <view v-if="detail.annualIncreaseRate" class="info-row">
          <text class="info-key">年递增率</text>
          <text class="info-val">{{ (detail.annualIncreaseRate * 100).toFixed(1) }}%</text>
        </view>
      </view>

      <!-- 意向金信息 -->
      <view v-if="detail.depositAmount" class="section-title"><text>意向金</text></view>
      <view v-if="detail.depositAmount" class="info-card">
        <view class="info-row">
          <text class="info-key">应缴金额</text>
          <text class="info-val">{{ formatMoney(detail.totalDepositAmount || detail.depositAmount) }} 元</text>
        </view>
        <view class="info-row">
          <text class="info-key">已缴金额</text>
          <text class="info-val">{{ formatMoney(detail.depositPaidAmount) }} 元</text>
        </view>
        <view class="info-row">
          <text class="info-key">缴纳状态</text>
          <view class="info-val">
            <view class="deposit-badge" :class="'deposit-' + getDepositType(detail.intentionDepositStatus)">
              <text>{{ getDepositLabel(detail.intentionDepositStatus) }}</text>
            </view>
          </view>
        </view>
        <view v-if="detail.depositDueDate" class="info-row">
          <text class="info-key">缴纳截止</text>
          <text class="info-val">{{ formatDate(detail.depositDueDate) }}</text>
        </view>
      </view>

      <!-- 确认状态 -->
      <view v-if="detail.confirmationStatus" class="section-title"><text>确认状态</text></view>
      <view v-if="detail.confirmationStatus" class="info-card">
        <view class="info-row">
          <text class="info-key">确认编号</text>
          <text class="info-val">{{ detail.confirmationNo || '-' }}</text>
        </view>
        <view class="info-row">
          <text class="info-key">确认状态</text>
          <view class="info-val">
            <view class="status-badge sm" :class="'status-' + getConfirmType(detail.confirmationStatus)">
              <text>{{ getConfirmLabel(detail.confirmationStatus) }}</text>
            </view>
          </view>
        </view>
        <view v-if="detail.confirmationDate" class="info-row">
          <text class="info-key">确认日期</text>
          <text class="info-val">{{ formatDate(detail.confirmationDate) }}</text>
        </view>
        <view v-if="detail.confirmedBy" class="info-row">
          <text class="info-key">确认人</text>
          <text class="info-val">{{ detail.confirmedBy }}</text>
        </view>
      </view>

      <view class="bottom-spacer"></view>
    </scroll-view>
  </view>
</template>

<script setup>
import { ref, computed } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { getIntentionDetail } from '../api/intention'
import { formatDate, formatMoney } from '@/utils/format'

var intentionId = ref('')
var detail = ref({})
var loading = ref(false)

var statusMap = {
  ACTIVE: { label: '有效', type: 'success' },
  CONVERTED: { label: '已转化', type: 'primary' },
  EXPIRED: { label: '已过期', type: 'danger' },
  CANCELLED: { label: '已取消', type: 'info' }
}

function getStatusLabel(s) { return (statusMap[s] || {}).label || s || '未知' }
function getStatusType(s) { return (statusMap[s] || {}).type || 'info' }

function getPriorityLabel(l) {
  var m = { HIGH: '高', MEDIUM: '中', LOW: '低' }
  return m[l] || '中'
}

function getPaymentMethodLabel(m) {
  var map = { MONTHLY: '月付', QUARTERLY: '季付', SEMI_ANNUAL: '半年付', ANNUAL: '年付' }
  return map[m] || m || '-'
}

var depositMap = {
  PAID: { label: '已缴纳', type: 'success' },
  UNPAID: { label: '未缴纳', type: 'warning' },
  PARTIAL: { label: '部分缴纳', type: 'warning' },
  REFUNDED: { label: '已退还', type: 'info' }
}

function getDepositLabel(s) { return (depositMap[s] || {}).label || s || '-' }
function getDepositType(s) { return (depositMap[s] || {}).type || 'info' }

var confirmMap = {
  DRAFT: { label: '草稿', type: 'info' },
  PENDING: { label: '待确认', type: 'warning' },
  CONFIRMED: { label: '已确认', type: 'success' },
  REJECTED: { label: '已驳回', type: 'danger' },
  VOIDED: { label: '已作废', type: 'info' }
}

function getConfirmLabel(s) { return (confirmMap[s] || {}).label || s || '-' }
function getConfirmType(s) { return (confirmMap[s] || {}).type || 'info' }

var isExpiring = computed(function() {
  if (!detail.value.expiryDate) return false
  var diff = new Date(detail.value.expiryDate).getTime() - Date.now()
  return diff > 0 && diff < 7 * 24 * 60 * 60 * 1000
})

onLoad(function(options) {
  intentionId.value = options.id
  loadDetail()
})

async function loadDetail() {
  if (!intentionId.value) return
  loading.value = true
  try {
    var res = await getIntentionDetail(intentionId.value)
    detail.value = res.data || {}
  } catch (e) {
    uni.showToast({ title: '加载失败', icon: 'none' })
  } finally {
    loading.value = false
  }
}

</script>

<style lang="scss" scoped>
.detail-page {
  min-height: 100vh;
  background-color: $bg-page;
  display: flex;
  flex-direction: column;
}

.loading-wrapper {
  display: flex; flex-direction: column; align-items: center;
  justify-content: center; padding-top: 200rpx;
}

.loading-spinner {
  width: 48rpx; height: 48rpx; border: 4rpx solid $border-color;
  border-top-color: $brand-primary; border-radius: 50%;
  animation: spin 0.8s linear infinite; margin-bottom: 16rpx;
}

@keyframes spin { to { transform: rotate(360deg); } }

.loading-text { font-size: $font-sm; color: $text-secondary; }

.detail-scroll { flex: 1; }

.brand-header {
  display: flex; align-items: center; gap: 20rpx;
  background: $bg-card; margin: 16rpx 32rpx; padding: 28rpx; border-radius: $radius-md;
}

.brand-avatar-lg {
  width: 96rpx; height: 96rpx; border-radius: 24rpx;
  background: linear-gradient(135deg, #667eea, #764ba2);
  display: flex; align-items: center; justify-content: center;
  flex-shrink: 0; font-size: 40rpx; font-weight: 600; color: #fff;
}

.brand-info { flex: 1; min-width: 0; }

.brand-name {
  display: block; font-size: 32rpx; font-weight: 600; color: $text-primary;
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}

.intention-no { display: block; font-size: 22rpx; color: $text-muted; margin-top: 4rpx; }

.status-badge {
  display: inline-flex; align-items: center; padding: 6rpx 16rpx;
  border-radius: 8rpx; font-size: 22rpx; font-weight: 600; flex-shrink: 0;
  &.sm { font-size: 20rpx; padding: 4rpx 12rpx; }
}

.status-success { background: #E6FFF5; color: $color-success; }
.status-primary { background: #E8EEFF; color: $brand-primary; }
.status-danger { background: #FFE8EB; color: $color-danger; }
.status-warning { background: #FFF8E6; color: #D49800; }
.status-info { background: #F0F2F5; color: $color-info; }

.section-title { font-size: 30rpx; font-weight: 600; color: $text-primary; padding: 32rpx 32rpx 16rpx; }

.info-card { background: $bg-card; margin: 0 32rpx; border-radius: $radius-md; padding: 4rpx 0; }

.info-row {
  display: flex; padding: 20rpx 28rpx; font-size: 26rpx;
  &:not(:last-child) { border-bottom: 2rpx solid $bg-page; }
}

.info-key { color: $text-secondary; width: 160rpx; flex-shrink: 0; }

.info-val {
  color: $text-primary; flex: 1; text-align: right; font-weight: 500;
  display: flex; align-items: center; justify-content: flex-end;
}

.text-danger { color: $color-danger !important; }

.priority { display: flex; align-items: center; gap: 8rpx; font-size: 22rpx; font-weight: 600; }
.priority-dot { width: 16rpx; height: 16rpx; border-radius: 50%; }
.priority-high .priority-dot { background: $color-danger; }
.priority-high { color: $color-danger; }
.priority-medium .priority-dot { background: $color-warning; }
.priority-medium { color: #D49800; }
.priority-low .priority-dot { background: $color-success; }
.priority-low { color: $color-success; }

.deposit-badge {
  display: inline-flex; align-items: center; padding: 4rpx 12rpx;
  border-radius: 8rpx; font-size: 20rpx; font-weight: 600;
}
.deposit-success { background: #E6FFF5; color: $color-success; }
.deposit-warning { background: #FFF8E6; color: #D49800; }
.deposit-info { background: #F0F2F5; color: $color-info; }

.bottom-spacer { height: 100rpx; }
</style>
