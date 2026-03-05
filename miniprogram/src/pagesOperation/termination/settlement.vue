<template>
  <view class="settlement-page">
    <view v-if="loading" class="loading-wrap">
      <text>加载中...</text>
    </view>

    <scroll-view v-else scroll-y class="settlement-scroll" :style="{ height: scrollHeight + 'px' }">
      <!-- 结算总览 -->
      <view class="summary-card">
        <view class="summary-header">
          <text class="summary-title">费用结算总览</text>
        </view>
        <view class="summary-grid">
          <view class="summary-item">
            <text class="summary-value amount-danger">{{ formatMoney(settlement.totalPayable) }}</text>
            <text class="summary-label">应付总额</text>
          </view>
          <view class="summary-item">
            <text class="summary-value amount-success">{{ formatMoney(settlement.totalRefundable) }}</text>
            <text class="summary-label">应退总额</text>
          </view>
          <view class="summary-item summary-item--full">
            <text class="summary-value" :class="netAmount >= 0 ? 'amount-danger' : 'amount-success'">
              {{ netAmount >= 0 ? '' : '-' }}{{ formatMoney(Math.abs(netAmount)) }}
            </text>
            <text class="summary-label">{{ netAmount >= 0 ? '商户应付净额' : '应退商户净额' }}</text>
          </view>
        </view>
      </view>

      <!-- 应付费用明细 -->
      <view v-if="payableItems.length > 0" class="section-card">
        <view class="section-header">
          <text class="section-icon">&#x1F4B8;</text>
          <text class="section-title">应付费用</text>
        </view>
        <view class="fee-list">
          <view v-for="(item, idx) in payableItems" :key="'p-' + idx" class="fee-item">
            <view class="fee-info">
              <text class="fee-name">{{ item.feeName || item.name || '-' }}</text>
              <text class="fee-desc">{{ item.period || item.description || '' }}</text>
            </view>
            <text class="fee-amount amount-danger">{{ formatMoney(item.amount) }}</text>
          </view>
        </view>
      </view>

      <!-- 应退费用明细 -->
      <view v-if="refundableItems.length > 0" class="section-card">
        <view class="section-header">
          <text class="section-icon">&#x1F4B0;</text>
          <text class="section-title">应退费用</text>
        </view>
        <view class="fee-list">
          <view v-for="(item, idx) in refundableItems" :key="'r-' + idx" class="fee-item">
            <view class="fee-info">
              <text class="fee-name">{{ item.feeName || item.name || '-' }}</text>
              <text class="fee-desc">{{ item.period || item.description || '' }}</text>
            </view>
            <text class="fee-amount amount-success">{{ formatMoney(item.amount) }}</text>
          </view>
        </view>
      </view>

      <!-- 无费用 -->
      <view v-if="payableItems.length === 0 && refundableItems.length === 0" class="empty-state">
        <text class="empty-icon">&#x1F4CB;</text>
        <text class="empty-text">暂无结算费用</text>
      </view>

      <view class="bottom-spacer"></view>
    </scroll-view>
  </view>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { getTerminationSettlement } from '../api/termination'
import { formatMoney } from '@/utils/format'

var loading = ref(true)
var settlement = ref({})
var scrollHeight = ref(500)
var terminationId = ref(null)

var payableItems = computed(function() {
  return settlement.value.payableItems || []
})

var refundableItems = computed(function() {
  return settlement.value.refundableItems || []
})

var netAmount = computed(function() {
  var payable = Number(settlement.value.totalPayable) || 0
  var refundable = Number(settlement.value.totalRefundable) || 0
  return payable - refundable
})

onLoad(function(options) {
  terminationId.value = options.id
})

onMounted(function() {
  var sysInfo = uni.getSystemInfoSync()
  scrollHeight.value = sysInfo.windowHeight
  if (terminationId.value) {
    fetchSettlement()
  }
})

async function fetchSettlement() {
  loading.value = true
  try {
    var res = await getTerminationSettlement(terminationId.value)
    if (res.data) {
      settlement.value = res.data
    }
  } catch (e) {
    uni.showToast({ title: '加载结算数据失败', icon: 'none' })
  } finally {
    loading.value = false
  }
}
</script>

<style lang="scss" scoped>
.settlement-page {
  min-height: 100vh;
  background: $bg-page;
}

.loading-wrap {
  display: flex; align-items: center; justify-content: center;
  height: 300rpx; font-size: 28rpx; color: $text-muted;
}

/* Summary card */
.summary-card {
  background: linear-gradient(135deg, #2B5AED, #5B8DEF);
  margin: 16rpx 32rpx; border-radius: $radius-md; padding: 28rpx; color: #fff;
}

.summary-header { margin-bottom: 20rpx; }
.summary-title { font-size: 30rpx; font-weight: 600; }

.summary-grid { display: flex; flex-wrap: wrap; gap: 16rpx; }

.summary-item {
  flex: 1; min-width: 40%; text-align: center;
  background: rgba(255, 255, 255, 0.15); border-radius: 12rpx; padding: 20rpx 12rpx;
}
.summary-item--full { flex-basis: 100%; }

.summary-value { display: block; font-size: 36rpx; font-weight: bold; }
.summary-label { display: block; font-size: 22rpx; opacity: 0.8; margin-top: 4rpx; }

.amount-danger { color: #FF6B6B; }
.amount-success { color: #51CF66; }

.summary-card .amount-danger { color: #FFB4B4; }
.summary-card .amount-success { color: #A3E4B0; }

/* Section card */
.section-card {
  background: $bg-card; border-radius: $radius-md;
  margin: 16rpx 32rpx; padding: 28rpx; box-shadow: $shadow-card;
}

.section-header { display: flex; align-items: center; margin-bottom: 20rpx; }
.section-icon { font-size: 28rpx; margin-right: 10rpx; }
.section-title { font-size: 28rpx; font-weight: 600; color: $text-primary; }

/* Fee list */
.fee-list {}
.fee-item {
  display: flex; align-items: center; justify-content: space-between;
  padding: 16rpx 0; border-bottom: 1rpx solid $bg-page;
  &:last-child { border-bottom: none; }
}
.fee-info { flex: 1; min-width: 0; }
.fee-name { display: block; font-size: 26rpx; color: $text-primary; font-weight: 500; }
.fee-desc { display: block; font-size: 22rpx; color: $text-muted; margin-top: 2rpx; }
.fee-amount { font-size: 28rpx; font-weight: 600; flex-shrink: 0; margin-left: 16rpx; }

.empty-state {
  display: flex; flex-direction: column; align-items: center;
  justify-content: center; padding: 120rpx 0;
}
.empty-icon { font-size: 60rpx; margin-bottom: 12rpx; }
.empty-text { font-size: 26rpx; color: $text-muted; }

.bottom-spacer { height: 32rpx; }
</style>
