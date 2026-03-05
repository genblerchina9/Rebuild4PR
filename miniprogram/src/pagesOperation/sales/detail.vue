<template>
  <view class="detail-page">
    <view v-if="loading" class="loading-wrap">
      <text>加载中...</text>
    </view>

    <view v-else-if="!report" class="empty-state">
      <text class="empty-icon">&#x26A0;</text>
      <text class="empty-text">记录不存在</text>
    </view>

    <scroll-view v-else scroll-y class="detail-scroll" :style="{ height: scrollHeight + 'px' }">
      <!-- 金额卡片 -->
      <view class="amount-card">
        <text class="amount-label">销售金额</text>
        <view class="amount-row">
          <text class="amount-prefix">&#xA5;</text>
          <text class="amount-value">{{ formatMoney(report.salesAmount) }}</text>
        </view>
        <view class="amount-status" :class="'badge-' + getStatusType(report.status)">
          <text>{{ getStatusLabel(report.status) }}</text>
        </view>
      </view>

      <!-- 详细信息 -->
      <view class="section-card">
        <view class="section-header">
          <text class="section-icon">&#x1F4CB;</text>
          <text class="section-title">填报信息</text>
        </view>
        <view class="desc-list">
          <view class="desc-item">
            <text class="desc-label">上报日期</text>
            <text class="desc-value">{{ report.reportDate || '-' }}</text>
          </view>
          <view class="desc-item">
            <text class="desc-label">所属月份</text>
            <text class="desc-value">{{ report.reportMonth || '-' }}</text>
          </view>
          <view class="desc-item">
            <text class="desc-label">填报类型</text>
            <text class="desc-value">{{ getReportTypeLabel(report.reportType) }}</text>
          </view>
          <view class="desc-item">
            <text class="desc-label">填报人</text>
            <text class="desc-value">{{ report.reportedBy || '-' }}</text>
          </view>
          <view class="desc-item">
            <text class="desc-label">填报时间</text>
            <text class="desc-value">{{ formatDate(report.reportTime, 'YYYY-MM-DD HH:mm') }}</text>
          </view>
          <view v-if="report.remark" class="desc-item desc-item--block">
            <text class="desc-label">备注</text>
            <text class="desc-value desc-value--full">{{ report.remark }}</text>
          </view>
        </view>
      </view>

      <!-- 审核信息 -->
      <view v-if="report.status === 'APPROVED' || report.status === 'REJECTED'" class="section-card">
        <view class="section-header">
          <text class="section-icon">&#x2705;</text>
          <text class="section-title">审核信息</text>
        </view>
        <view class="desc-list">
          <view class="desc-item">
            <text class="desc-label">审核结果</text>
            <text class="desc-value" :class="report.status === 'APPROVED' ? 'text-success' : 'text-danger'">
              {{ report.status === 'APPROVED' ? '通过' : '驳回' }}
            </text>
          </view>
          <view v-if="report.auditBy" class="desc-item">
            <text class="desc-label">审核人</text>
            <text class="desc-value">{{ report.auditBy }}</text>
          </view>
          <view v-if="report.auditTime" class="desc-item">
            <text class="desc-label">审核时间</text>
            <text class="desc-value">{{ formatDate(report.auditTime, 'YYYY-MM-DD HH:mm') }}</text>
          </view>
          <view v-if="report.auditRemark" class="desc-item desc-item--block">
            <text class="desc-label">审核意见</text>
            <text class="desc-value desc-value--full">{{ report.auditRemark }}</text>
          </view>
        </view>
      </view>

      <view class="bottom-spacer"></view>
    </scroll-view>
  </view>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { getSalesReportDetail } from '../api/salesReport'
import { formatDate, formatMoney } from '@/utils/format'

var loading = ref(true)
var report = ref(null)
var scrollHeight = ref(500)
var reportId = ref(null)

var statusMap = {
  PENDING: { label: '待审核', type: 'warning' },
  APPROVED: { label: '已通过', type: 'success' },
  REJECTED: { label: '已驳回', type: 'danger' },
  WITHDRAWN: { label: '已撤回', type: 'info' }
}

function getStatusLabel(s) { return (statusMap[s] || {}).label || s || '未知' }
function getStatusType(s) { return (statusMap[s] || {}).type || 'info' }

function getReportTypeLabel(type) {
  var map = { MERCHANT_SELF: '商户自报', SYSTEM_IMPORT: '系统导入', MANUAL_ENTRY: '运营录入' }
  return map[type] || type || '-'
}

onLoad(function(options) {
  reportId.value = options.id
})

onMounted(function() {
  var sysInfo = uni.getSystemInfoSync()
  scrollHeight.value = sysInfo.windowHeight
  if (reportId.value) {
    fetchDetail()
  }
})

async function fetchDetail() {
  loading.value = true
  try {
    var res = await getSalesReportDetail(reportId.value)
    if (res.data) {
      report.value = res.data
    }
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

/* Amount card */
.amount-card {
  background: linear-gradient(135deg, #2B5AED, #5B8DEF); color: #fff;
  margin: 16rpx 32rpx; padding: 32rpx; border-radius: $radius-md;
  text-align: center; position: relative;
}
.amount-label { font-size: 24rpx; opacity: 0.8; }
.amount-row { display: flex; align-items: baseline; justify-content: center; margin: 12rpx 0; }
.amount-prefix { font-size: 28rpx; margin-right: 4rpx; }
.amount-value { font-size: 56rpx; font-weight: bold; }
.amount-status {
  display: inline-block; padding: 4rpx 20rpx; border-radius: 999rpx;
  font-size: 22rpx; font-weight: 500; margin-top: 8rpx;
}
.badge-warning { background: rgba(255, 184, 0, 0.25); }
.badge-success { background: rgba(16, 185, 129, 0.25); }
.badge-danger { background: rgba(239, 68, 68, 0.25); }
.badge-info { background: rgba(255, 255, 255, 0.2); }

/* Section card */
.section-card {
  background: $bg-card; border-radius: $radius-md;
  margin: 16rpx 32rpx; padding: 28rpx; box-shadow: $shadow-card;
}
.section-header { display: flex; align-items: center; margin-bottom: 20rpx; }
.section-icon { font-size: 28rpx; margin-right: 10rpx; }
.section-title { font-size: 28rpx; font-weight: 600; color: $text-primary; }

/* Description list */
.desc-list {}
.desc-item {
  display: flex; justify-content: space-between; align-items: flex-start;
  padding: 12rpx 0; border-bottom: 1rpx solid $bg-page;
  &:last-child { border-bottom: none; }
}
.desc-item--block { flex-direction: column; }
.desc-label { font-size: 26rpx; color: $text-muted; flex-shrink: 0; }
.desc-value { font-size: 26rpx; color: $text-primary; text-align: right; }
.desc-value--full { text-align: left; margin-top: 8rpx; }
.text-success { color: $color-success; font-weight: 500; }
.text-danger { color: $color-danger; font-weight: 500; }

.bottom-spacer { height: 32rpx; }
</style>
