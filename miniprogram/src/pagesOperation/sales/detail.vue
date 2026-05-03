<template>
  <view class="detail-page">
    <view v-if="loading" class="page-loading">
      <view class="loading-spinner"></view>
      <text class="loading-text">加载中...</text>
    </view>

    <view v-else-if="!report" class="page-empty">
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

      <!-- 销售明细 -->
      <view v-if="report.items && report.items.length > 0" class="section-card">
        <view class="section-header">
          <text class="section-title">销售明细</text>
        </view>
        <view v-for="(item, idx) in report.items" :key="idx" class="item-row">
          <view class="item-top">
            <text class="item-type-badge">{{ getSalesTypeLabel(item.salesType) }}</text>
            <text class="item-amount">&#xA5; {{ formatMoney(item.subtotal || item.unitPrice) }}</text>
          </view>
          <view class="item-bottom">
            <text class="item-name">{{ item.productName || '-' }}</text>
            <text class="item-qty">x{{ item.quantity || 1 }}</text>
          </view>
        </view>
      </view>

      <!-- 支付明细 -->
      <view v-if="report.payments && report.payments.length > 0" class="section-card">
        <view class="section-header">
          <text class="section-title">支付明细</text>
        </view>
        <view v-for="(pm, idx) in report.payments" :key="idx" class="pay-row">
          <text class="pay-name">{{ pm.paymentMethodName || pm.paymentMethodCode }}</text>
          <text class="pay-amount">&#xA5; {{ formatMoney(pm.amount) }}</text>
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
          <view v-if="report.terminalNo" class="desc-item">
            <text class="desc-label">终端号</text>
            <text class="desc-value">{{ report.terminalNo }}</text>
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

      <!-- 小票附件 -->
      <view v-if="attachmentList.length > 0" class="section-card">
        <view class="section-header">
          <text class="section-icon">&#x1F4F7;</text>
          <text class="section-title">小票附件</text>
        </view>
        <view class="att-area">
          <image
            v-for="(att, idx) in attachmentList"
            :key="idx"
            :src="resolveImageUrl(att.url)"
            class="att-img"
            mode="aspectFill"
            @tap="previewImage(att.url)"
          />
        </view>
      </view>

      <view class="bottom-spacer"></view>
    </scroll-view>
  </view>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { getSalesReportDetail } from '../api/salesReport'
import { formatDate, formatMoney } from '@/utils/format'
import { BASE_URL } from '@/utils/request'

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

var salesTypeMap = {
  DINE_IN: '堂食',
  TAKEOUT: '外卖',
  GROUP_BUY: '团购',
  DELIVERY: '配送',
  ONLINE: '线上电商',
  OFFLINE: '线下门店',
  OTHER: '其他'
}

function getStatusLabel(s) { return (statusMap[s] || {}).label || s || '未知' }
function getStatusType(s) { return (statusMap[s] || {}).type || 'info' }
function getSalesTypeLabel(v) { return salesTypeMap[v] || v || '未知' }

function getReportTypeLabel(type) {
  var map = { MERCHANT_SELF: '商户自报', SYSTEM_IMPORT: '系统导入', MANUAL_ENTRY: '运营录入', OPERATION_PROXY: '运营代报' }
  return map[type] || type || '-'
}

var attachmentList = computed(function() {
  if (!report.value) return []
  var atts = report.value.attachments
  if (!atts) return []
  try {
    var parsed = typeof atts === 'string' ? JSON.parse(atts) : atts
    return Array.isArray(parsed) ? parsed : []
  } catch (e) {
    return []
  }
})

function resolveImageUrl(url) {
  if (!url) return ''
  if (url.startsWith('http')) return url
  return BASE_URL + url
}

function previewImage(url) {
  var fullUrl = resolveImageUrl(url)
  var urls = attachmentList.value.map(function(a) { return resolveImageUrl(a.url) })
  uni.previewImage({ current: fullUrl, urls: urls })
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

/* Amount card */
.amount-card {
  background: linear-gradient(135deg, #2563EB, #3B82F6); color: #fff;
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

/* Sales items */
.item-row {
  padding: 16rpx 0; border-bottom: 1rpx solid $bg-page;
  &:last-child { border-bottom: none; }
}
.item-top {
  display: flex; justify-content: space-between; align-items: center; margin-bottom: 8rpx;
}
.item-type-badge {
  display: inline-block; padding: 4rpx 16rpx; border-radius: 6rpx;
  font-size: 24rpx; font-weight: 500; background: rgba(37, 99, 235, 0.1); color: #2563EB;
}
.item-amount { font-size: 30rpx; font-weight: 600; color: $text-primary; }
.item-bottom { display: flex; justify-content: space-between; align-items: center; }
.item-name { font-size: 24rpx; color: $text-secondary; }
.item-qty { font-size: 24rpx; color: $text-muted; }

/* Payments */
.pay-row {
  display: flex; justify-content: space-between; align-items: center;
  padding: 12rpx 0; border-bottom: 1rpx solid $bg-page;
  &:last-child { border-bottom: none; }
}
.pay-name { font-size: 26rpx; color: $text-primary; }
.pay-amount { font-size: 26rpx; font-weight: 500; color: $text-primary; }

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

/* Attachments */
.att-area {
  display: flex; flex-wrap: wrap; gap: 16rpx;
}
.att-img {
  width: 160rpx; height: 160rpx; border-radius: 8rpx;
}

.bottom-spacer { height: 32rpx; }
</style>
