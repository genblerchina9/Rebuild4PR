<template>
  <view class="detail-page">
    <scroll-view scroll-y class="detail-scroll" :style="{ height: scrollHeight + 'px' }">
      <!-- 状态头部 -->
      <view class="status-header" :class="'header-' + getStatusType(info.status)">
        <text class="status-title">{{ getStatusLabel(info.status) }}</text>
        <text class="status-desc">{{ info.merchantName || '-' }} · {{ info.shopName || '-' }}</text>

        <!-- 步骤条 -->
        <view class="header-progress">
          <view v-for="(step, idx) in steps" :key="idx" class="step-item">
            <view class="step-circle" :class="{ done: idx < stepIndex, current: idx === stepIndex }">
              <text v-if="idx < stepIndex" class="step-check">&#x2713;</text>
              <text v-else class="step-num">{{ idx + 1 }}</text>
            </view>
            <text class="step-label" :class="{ active: idx <= stepIndex }">{{ step }}</text>
            <view v-if="idx < steps.length - 1" class="step-line" :class="{ done: idx < stepIndex }"></view>
          </view>
        </view>
      </view>

      <!-- 基本信息 -->
      <view class="section-card">
        <text class="section-title">基本信息</text>
        <view class="info-grid">
          <view class="info-cell">
            <text class="cell-label">合同编号</text>
            <text class="cell-value">{{ info.contractNo || '-' }}</text>
          </view>
          <view class="info-cell">
            <text class="cell-label">装修类型</text>
            <text class="cell-value">{{ getRenovationTypeLabel(info.renovationType) }}</text>
          </view>
          <view class="info-cell">
            <text class="cell-label">申请日期</text>
            <text class="cell-value">{{ formatDate(info.applyDate) }}</text>
          </view>
          <view class="info-cell">
            <text class="cell-label">计划完工</text>
            <text class="cell-value">{{ formatDate(info.plannedEndDate) }}</text>
          </view>
          <view class="info-cell">
            <text class="cell-label">实际开业</text>
            <text class="cell-value">{{ formatDate(info.openingDate) || '待定' }}</text>
          </view>
          <view class="info-cell">
            <text class="cell-label">装修负责人</text>
            <text class="cell-value">{{ info.renovationManager || '-' }}</text>
          </view>
        </view>
        <view v-if="info.remark" class="remark-section">
          <text class="cell-label">备注</text>
          <text class="remark-text">{{ info.remark }}</text>
        </view>
      </view>

      <!-- 装修费用 -->
      <view class="section-card">
        <view class="section-header-row">
          <text class="section-title-inline">装修费用</text>
          <text class="fee-total" v-if="fees.length > 0">合计 ¥{{ getTotalFee() }}</text>
        </view>
        <view v-if="fees.length === 0" class="empty-hint">
          <text>暂无费用记录</text>
        </view>
        <view v-for="fee in fees" :key="fee.id" class="fee-item">
          <view class="fee-left">
            <text class="fee-name">{{ fee.feeItemName || '-' }}</text>
            <text class="fee-time">{{ formatDate(fee.createTime) }}</text>
          </view>
          <text class="fee-amount">¥{{ formatMoney(fee.amount) }}</text>
        </view>
      </view>

      <!-- 施工进度 -->
      <view class="section-card">
        <text class="section-title">施工进度</text>
        <view v-if="progress.length === 0" class="empty-hint">
          <text>暂无进度记录</text>
        </view>
        <view class="timeline">
          <view v-for="(item, idx) in progress" :key="item.id || idx" class="timeline-item">
            <view class="timeline-dot" :class="{ first: idx === 0 }"></view>
            <view v-if="idx < progress.length - 1" class="timeline-line"></view>
            <view class="timeline-content">
              <view class="timeline-top">
                <text class="timeline-type">{{ item.progressType || '进度更新' }}</text>
                <text class="timeline-time">{{ formatDate(item.createTime) }}</text>
              </view>
              <text class="timeline-desc">{{ item.description || '-' }}</text>
              <view v-if="item.attachments && item.attachments.length > 0" class="timeline-photos">
                <image
                  v-for="(photo, pIdx) in item.attachments"
                  :key="pIdx"
                  :src="resolveImageUrl(photo)"
                  class="timeline-photo"
                  mode="aspectFill"
                  @tap="previewImage(photo, item.attachments)"
                />
              </view>
            </view>
          </view>
        </view>
      </view>

      <view style="height: 48rpx;"></view>
    </scroll-view>
  </view>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { getRenovationDetail, getRenovationFees, getRenovationProgress } from '../api/renovation'
import { formatDate, formatMoney } from '@/utils/format'
import { resolveImageUrl } from '../utils/image'

var id = ref('')
var info = ref({})
var fees = ref([])
var progress = ref([])
var scrollHeight = ref(500)

var steps = ['待进场', '审图', '装修中', '待开业', '已开业']

var statusMap = {
  PENDING_ENTRY: { label: '待进场', type: 'warning' },
  PENDING_REVIEW: { label: '待审图', type: 'info' },
  REVIEW_APPROVED: { label: '审图通过', type: 'primary' },
  REVIEW_REJECTED: { label: '审图驳回', type: 'danger' },
  RENOVATING: { label: '装修中', type: 'primary' },
  PENDING_OPENING: { label: '待开业', type: 'success' },
  OPENED: { label: '已开业', type: 'success' }
}

function getStatusLabel(s) { return (statusMap[s] || {}).label || s || '未知' }
function getStatusType(s) { return (statusMap[s] || {}).type || 'info' }

function getRenovationTypeLabel(type) {
  var map = { STANDARD: '标准装修', SIMPLE: '简装', MAJOR: '大型装修' }
  return map[type] || type || '-'
}

var stepIndex = computed(function() {
  var map = { PENDING_ENTRY: 0, PENDING_REVIEW: 1, REVIEW_APPROVED: 1, REVIEW_REJECTED: 1, RENOVATING: 2, PENDING_OPENING: 3, OPENED: 4 }
  return map[info.value.status] != null ? map[info.value.status] : -1
})

function getTotalFee() {
  var total = 0
  for (var i = 0; i < fees.value.length; i++) {
    total += Number(fees.value[i].amount) || 0
  }
  return formatMoney(total)
}

function previewImage(current, list) {
  if (!current) return
  var urls = (list || []).map(function(p) { return resolveImageUrl(p) })
  uni.previewImage({ current: resolveImageUrl(current), urls: urls })
}

onLoad(function(query) {
  id.value = query.id
  loadDetail()
})

onMounted(function() {
  var sysInfo = uni.getSystemInfoSync()
  scrollHeight.value = sysInfo.windowHeight
})

async function loadDetail() {
  if (!id.value) return
  try {
    var res = await getRenovationDetail(id.value)
    info.value = res.data || {}
    loadFees()
    loadProgress()
  } catch (e) {
    uni.showToast({ title: '加载失败', icon: 'none' })
  }
}

async function loadFees() {
  try {
    var res = await getRenovationFees(id.value)
    fees.value = res.data || []
  } catch (e) { fees.value = [] }
}

async function loadProgress() {
  try {
    var res = await getRenovationProgress(id.value)
    progress.value = res.data || []
  } catch (e) { progress.value = [] }
}

</script>

<style lang="scss" scoped>
.detail-page { min-height: 100vh; background-color: $bg-page; display: flex; flex-direction: column; }

.detail-scroll { flex: 1; }

// 状态头部
.status-header {
  padding: 40rpx 32rpx 32rpx; color: #fff;
  &.header-warning { background: linear-gradient(135deg, #FFB800, #FF9500); }
  &.header-primary { background: linear-gradient(135deg, #2B5AED, #5B8DEF); }
  &.header-info { background: linear-gradient(135deg, #748DA6, #9BB5C8); }
  &.header-success { background: linear-gradient(135deg, #00C48C, #00E6A0); }
}
.status-title { display: block; font-size: 36rpx; font-weight: 700; }
.status-desc { display: block; font-size: 24rpx; opacity: 0.85; margin-top: 8rpx; }

.header-progress {
  display: flex; align-items: flex-start; justify-content: space-between; margin-top: 32rpx;
}
.step-item { display: flex; flex-direction: column; align-items: center; flex: 1; position: relative; }
.step-circle {
  width: 44rpx; height: 44rpx; border-radius: 50%; background: rgba(255,255,255,0.3);
  display: flex; align-items: center; justify-content: center; z-index: 1;
  &.done { background: rgba(255,255,255,0.9); }
  &.current { background: #fff; box-shadow: 0 0 0 4rpx rgba(255,255,255,0.5); }
}
.step-check { font-size: 24rpx; color: $color-success; font-weight: 700; }
.step-num { font-size: 20rpx; color: rgba(255,255,255,0.6); }
.step-circle.done .step-num { color: $brand-primary; }
.step-circle.current .step-num { color: $brand-primary; font-weight: 700; }
.step-label { font-size: 20rpx; color: rgba(255,255,255,0.5); margin-top: 8rpx; &.active { color: #fff; } }
.step-line {
  position: absolute; top: 22rpx; left: 55%; right: -45%;
  height: 4rpx; background: rgba(255,255,255,0.2); z-index: 0;
  &.done { background: rgba(255,255,255,0.7); }
}

// 卡片
.section-card {
  background: $bg-card; margin: 16rpx 32rpx; border-radius: $radius-md;
  padding: 28rpx; box-shadow: $shadow-card;
}
.section-title { font-size: 28rpx; font-weight: 600; color: $text-primary; display: block; margin-bottom: 16rpx; }
.section-header-row { display: flex; align-items: center; justify-content: space-between; margin-bottom: 16rpx; }
.section-title-inline { font-size: 28rpx; font-weight: 600; color: $text-primary; }
.fee-total { font-size: 28rpx; color: $color-danger; font-weight: 600; }

.info-grid { display: flex; flex-wrap: wrap; }
.info-cell { width: 50%; padding: 8rpx 0; }
.cell-label { font-size: 22rpx; color: $text-muted; display: block; }
.cell-value { font-size: 24rpx; color: $text-primary; font-weight: 500; display: block; margin-top: 4rpx; }

.remark-section { margin-top: 16rpx; padding-top: 16rpx; border-top: 2rpx solid $bg-page; }
.remark-text { font-size: 24rpx; color: $text-secondary; display: block; margin-top: 8rpx; line-height: 1.6; }

.empty-hint { padding: 32rpx 0; text-align: center; font-size: 24rpx; color: $text-muted; }

// 费用
.fee-item {
  display: flex; align-items: center; justify-content: space-between; padding: 16rpx 0;
  &:not(:last-child) { border-bottom: 2rpx solid $bg-page; }
}
.fee-left { flex: 1; min-width: 0; }
.fee-name { font-size: 26rpx; color: $text-primary; display: block; }
.fee-time { font-size: 22rpx; color: $text-muted; display: block; margin-top: 4rpx; }
.fee-amount { font-size: 28rpx; color: $color-danger; font-weight: 600; flex-shrink: 0; }

// 时间线
.timeline { padding-left: 16rpx; }
.timeline-item { display: flex; position: relative; padding-bottom: 24rpx; padding-left: 28rpx; }
.timeline-dot {
  position: absolute; left: 0; top: 8rpx; width: 16rpx; height: 16rpx;
  border-radius: 50%; background: $border-color; z-index: 1;
  &.first { background: $brand-primary; }
}
.timeline-line { position: absolute; left: 7rpx; top: 28rpx; bottom: 0; width: 2rpx; background: $border-color; }
.timeline-content { flex: 1; min-width: 0; }
.timeline-top { display: flex; justify-content: space-between; margin-bottom: 8rpx; }
.timeline-type { font-size: 26rpx; color: $text-primary; font-weight: 500; }
.timeline-time { font-size: 22rpx; color: $text-muted; }
.timeline-desc { font-size: 24rpx; color: $text-secondary; line-height: 1.5; }
.timeline-photos { display: flex; gap: 12rpx; margin-top: 12rpx; flex-wrap: wrap; }
.timeline-photo { width: 120rpx; height: 120rpx; border-radius: 8rpx; }
</style>
