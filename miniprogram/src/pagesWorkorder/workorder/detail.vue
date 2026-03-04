<template>
  <view class="detail-page">
    <!-- 导航栏 -->
    <view class="nav-bar">
      <view class="nav-back" @tap="goBack">
        <text>‹</text>
      </view>
      <text class="nav-bar-title">工单详情</text>
    </view>

    <!-- 步骤条 -->
    <view class="steps-bar">
      <view
        v-for="(step, idx) in steps"
        :key="idx"
        class="step"
        :class="{ done: idx < currentStep, current: idx === currentStep }"
      >
        <view class="step-dot">
          <text v-if="idx < currentStep">✓</text>
          <text v-else>{{ idx + 1 }}</text>
        </view>
        <text class="step-label">{{ step }}</text>
        <view v-if="idx < steps.length - 1" class="step-line"></view>
      </view>
    </view>

    <!-- 内容滚动 -->
    <scroll-view scroll-y class="detail-scroll">
      <!-- 基本信息 -->
      <view class="info-section">
        <view class="info-row">
          <text class="info-key">工单编号</text>
          <text class="info-val">{{ detail.orderNo || '-' }}</text>
        </view>
        <view class="info-row">
          <text class="info-key">类型</text>
          <text class="info-val">{{ getTypeIcon(detail.type) }} {{ getTypeLabel(detail.type) }}</text>
        </view>
        <view class="info-row">
          <text class="info-key">优先级</text>
          <view class="info-val">
            <view class="priority" :class="'priority-' + (detail.priority || 'medium')">
              <view class="priority-dot"></view>
              <text>{{ getPriorityLabel(detail.priority) }}</text>
            </view>
          </view>
        </view>
        <view class="info-row">
          <text class="info-key">位置</text>
          <text class="info-val">{{ detail.location || '-' }}</text>
        </view>
        <view class="info-row">
          <text class="info-key">处理人</text>
          <text class="info-val">{{ detail.handler || '-' }}</text>
        </view>
        <view class="info-row">
          <text class="info-key">创建时间</text>
          <text class="info-val">{{ formatDate(detail.createTime) }}</text>
        </view>
      </view>

      <!-- 问题描述 -->
      <view class="section-title">
        <text>问题描述</text>
      </view>
      <view class="desc-card">
        <text class="desc-text">{{ detail.description || '暂无描述' }}</text>
      </view>

      <!-- 现场照片 -->
      <view v-if="detail.images && detail.images.length > 0" class="section-title">
        <text>现场照片</text>
      </view>
      <view v-if="detail.images && detail.images.length > 0" class="photo-row">
        <image
          v-for="(img, idx) in detail.images"
          :key="idx"
          :src="img"
          mode="aspectFill"
          class="photo-thumb"
          @tap="previewImage(img)"
        />
      </view>

      <!-- 处理记录 -->
      <view class="section-title">
        <text>处理记录</text>
      </view>
      <view class="timeline">
        <view
          v-for="(record, idx) in timeline"
          :key="idx"
          class="timeline-item"
        >
          <view class="timeline-left">
            <view
              class="timeline-dot"
              :class="idx === 0 ? 'active' : (record.type === 'done' ? 'success' : '')"
            >
              <text>{{ record.icon || '📝' }}</text>
            </view>
            <view v-if="idx < timeline.length - 1" class="timeline-line"></view>
          </view>
          <view class="timeline-content">
            <text class="timeline-title">{{ record.title }}</text>
            <text class="timeline-time">{{ record.time }} · {{ record.operator }}</text>
            <text v-if="record.desc" class="timeline-desc">{{ record.desc }}</text>
            <view v-if="record.photos && record.photos.length > 0" class="timeline-photos">
              <image
                v-for="(p, pIdx) in record.photos"
                :key="pIdx"
                :src="p"
                mode="aspectFill"
                class="timeline-photo"
                @tap="previewImage(p)"
              />
            </view>
          </view>
        </view>

        <!-- 空时间线 -->
        <view v-if="timeline.length === 0" class="empty-timeline">
          <text>暂无处理记录</text>
        </view>
      </view>

      <view class="bottom-spacer"></view>
    </scroll-view>

    <!-- 底部操作 -->
    <view class="bottom-actions" v-if="showActions">
      <view
        v-if="canTransfer"
        class="action-btn btn-outline"
        @tap="handleTransfer"
      >
        <text>转单</text>
      </view>
      <view
        v-if="canProcess"
        class="action-btn btn-primary"
        @tap="handleProcess"
      >
        <text>添加处理记录</text>
      </view>
      <view
        v-if="canComplete"
        class="action-btn btn-success"
        @tap="handleComplete"
      >
        <text>完成</text>
      </view>
      <view
        v-if="canAccept"
        class="action-btn btn-primary"
        @tap="handleAccept"
      >
        <text>接单</text>
      </view>
      <view
        v-if="canClaim"
        class="action-btn btn-primary"
        @tap="handleClaim"
      >
        <text>认领</text>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { getDetail, acceptOrder, processOrder, completeOrder, claimOrder } from '@/api/workOrder'
import { formatDate } from '@/utils/format'

const orderId = ref('')
const detail = ref({})
const loading = ref(false)

const steps = ['创建', '派单', '处理中', '完成', '验收']

const currentStep = computed(() => {
  const statusStepMap = {
    created: 0,
    pending: 0,
    assigned: 1,
    processing: 2,
    completed: 3,
    closed: 4,
    accepted: 4
  }
  return statusStepMap[detail.value.status] || 0
})

const timeline = computed(() => {
  return detail.value.logs || []
})

const showActions = computed(() => {
  const s = detail.value.status
  return s && s !== 'closed' && s !== 'accepted'
})

const canAccept = computed(() => detail.value.status === 'assigned')
const canProcess = computed(() => detail.value.status === 'processing')
const canComplete = computed(() => detail.value.status === 'processing')
const canTransfer = computed(() => ['assigned', 'processing'].includes(detail.value.status))
const canClaim = computed(() => detail.value.status === 'pending')

function getTypeIcon(type) {
  const icons = { repair: '🔧', inspection: '🔍', other: '📦' }
  return icons[type] || '📋'
}

function getTypeLabel(type) {
  const labels = { repair: '报修', inspection: '巡检', other: '其他' }
  return labels[type] || type || '其他'
}

function getPriorityLabel(priority) {
  const labels = { high: '紧急', medium: '一般', low: '低' }
  return labels[priority] || '一般'
}

function previewImage(url) {
  const urls = (detail.value.images || []).concat(
    (timeline.value || []).reduce((acc, r) => acc.concat(r.photos || []), [])
  )
  uni.previewImage({ current: url, urls })
}

onLoad((options) => {
  orderId.value = options.id
  loadDetail()
})

async function loadDetail() {
  if (!orderId.value) return
  loading.value = true
  try {
    const res = await getDetail(orderId.value)
    detail.value = res.data || {}
  } catch (e) {
    uni.showToast({ title: '加载失败', icon: 'none' })
  } finally {
    loading.value = false
  }
}

async function handleAccept() {
  try {
    await acceptOrder(orderId.value)
    uni.showToast({ title: '已接单', icon: 'success' })
    loadDetail()
  } catch (e) {
    uni.showToast({ title: '操作失败', icon: 'none' })
  }
}

function handleProcess() {
  // 简单处理记录输入
  uni.showModal({
    title: '添加处理记录',
    editable: true,
    placeholderText: '请输入处理进展...',
    success: async (res) => {
      if (res.confirm && res.content) {
        try {
          await processOrder(orderId.value, { content: res.content })
          uni.showToast({ title: '已添加', icon: 'success' })
          loadDetail()
        } catch (e) {
          uni.showToast({ title: '操作失败', icon: 'none' })
        }
      }
    }
  })
}

async function handleComplete() {
  uni.showModal({
    title: '完成工单',
    content: '确认该工单已处理完成？',
    success: async (res) => {
      if (res.confirm) {
        try {
          await completeOrder(orderId.value)
          uni.showToast({ title: '已完成', icon: 'success' })
          loadDetail()
        } catch (e) {
          uni.showToast({ title: '操作失败', icon: 'none' })
        }
      }
    }
  })
}

function handleTransfer() {
  uni.showToast({ title: '转单功能开发中', icon: 'none' })
}

async function handleClaim() {
  try {
    await claimOrder(orderId.value)
    uni.showToast({ title: '已认领', icon: 'success' })
    loadDetail()
  } catch (e) {
    uni.showToast({ title: '操作失败', icon: 'none' })
  }
}

function goBack() {
  uni.navigateBack()
}
</script>

<style lang="scss" scoped>
.detail-page {
  min-height: 100vh;
  background-color: $bg-page;
  display: flex;
  flex-direction: column;
}

// 导航栏
.nav-bar {
  height: 88rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  background: $bg-card;
  position: relative;
  flex-shrink: 0;
}

.nav-back {
  position: absolute;
  left: 32rpx;
  width: 64rpx;
  height: 64rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 40rpx;
  color: $text-primary;
  border-radius: 50%;

  &:active {
    background: $bg-page;
  }
}

.nav-bar-title {
  font-size: $font-lg;
  font-weight: 600;
  color: $text-primary;
}

// 步骤条
.steps-bar {
  display: flex;
  align-items: flex-start;
  padding: 32rpx 24rpx;
  background: $bg-card;
  flex-shrink: 0;
}

.step {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8rpx;
  flex: 1;
  position: relative;
}

.step-dot {
  width: 48rpx;
  height: 48rpx;
  border-radius: 50%;
  background: $border-color;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 22rpx;
  font-weight: 600;
  color: #fff;
  z-index: 1;
}

.step.done .step-dot {
  background: $color-success;
}

.step.current .step-dot {
  background: $brand-primary;
  box-shadow: 0 0 0 8rpx rgba(43, 90, 237, 0.2);
}

.step-label {
  font-size: 20rpx;
  color: $text-muted;
  text-align: center;
}

.step.done .step-label {
  color: $color-success;
}

.step.current .step-label {
  color: $brand-primary;
  font-weight: 600;
}

.step-line {
  position: absolute;
  top: 24rpx;
  left: 55%;
  right: -45%;
  height: 4rpx;
  background: $border-color;
}

.step.done .step-line {
  background: $color-success;
}

.step.current .step-line {
  background: linear-gradient(90deg, $brand-primary, $border-color);
}

// 滚动内容
.detail-scroll {
  flex: 1;
}

// 信息Section
.info-section {
  background: $bg-card;
  margin: 16rpx 32rpx;
  border-radius: $radius-md;
  padding: 4rpx 0;
}

.info-row {
  display: flex;
  padding: 20rpx 28rpx;
  font-size: 26rpx;

  &:not(:last-child) {
    border-bottom: 2rpx solid $bg-page;
  }
}

.info-key {
  color: $text-secondary;
  width: 160rpx;
  flex-shrink: 0;
}

.info-val {
  color: $text-primary;
  flex: 1;
  text-align: right;
  font-weight: 500;
  display: flex;
  align-items: center;
  justify-content: flex-end;
}

// 优先级
.priority {
  display: flex;
  align-items: center;
  gap: 8rpx;
  font-size: 22rpx;
  font-weight: 600;
}

.priority-dot {
  width: 16rpx;
  height: 16rpx;
  border-radius: 50%;
}

.priority-high .priority-dot { background: $color-danger; }
.priority-high { color: $color-danger; }
.priority-medium .priority-dot { background: $color-warning; }
.priority-medium { color: #D49800; }
.priority-low .priority-dot { background: $color-success; }
.priority-low { color: $color-success; }

// Section标题
.section-title {
  font-size: 30rpx;
  font-weight: 600;
  color: $text-primary;
  padding: 32rpx 32rpx 16rpx;
}

// 描述卡片
.desc-card {
  margin: 0 32rpx;
  background: $bg-card;
  border-radius: $radius-md;
  padding: 24rpx 28rpx;
}

.desc-text {
  font-size: 26rpx;
  color: $text-secondary;
  line-height: 1.6;
}

// 照片行
.photo-row {
  display: flex;
  gap: 12rpx;
  padding: 0 32rpx;
  flex-wrap: wrap;
}

.photo-thumb {
  width: 128rpx;
  height: 128rpx;
  border-radius: 12rpx;
  background: #F0F2F5;
}

// 时间线
.timeline {
  padding: 0 32rpx;
}

.timeline-item {
  display: flex;
  gap: 24rpx;
  position: relative;
  padding-bottom: 40rpx;
}

.timeline-left {
  display: flex;
  flex-direction: column;
  align-items: center;
}

.timeline-dot {
  width: 48rpx;
  height: 48rpx;
  border-radius: 50%;
  background: #E8EEFF;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  font-size: 24rpx;
  color: $brand-primary;

  &.active {
    background: $brand-primary;
    color: #fff;
  }

  &.success {
    background: #E6FFF5;
    color: $color-success;
  }
}

.timeline-line {
  width: 4rpx;
  flex: 1;
  background: $border-color;
  margin-top: 8rpx;
}

.timeline-content {
  flex: 1;
  min-width: 0;
  padding-top: 4rpx;
}

.timeline-title {
  display: block;
  font-size: 28rpx;
  font-weight: 500;
  color: $text-primary;
}

.timeline-time {
  display: block;
  font-size: 24rpx;
  color: $text-muted;
  margin-top: 4rpx;
}

.timeline-desc {
  display: block;
  font-size: 26rpx;
  color: $text-secondary;
  margin-top: 8rpx;
  line-height: 1.5;
}

.timeline-photos {
  display: flex;
  gap: 12rpx;
  margin-top: 16rpx;
}

.timeline-photo {
  width: 128rpx;
  height: 128rpx;
  border-radius: 12rpx;
  background: #F0F2F5;
}

.empty-timeline {
  text-align: center;
  padding: 40rpx;
  font-size: 26rpx;
  color: $text-muted;
}

// 底部间距
.bottom-spacer {
  height: 240rpx;
}

// 底部操作
.bottom-actions {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  background: $bg-card;
  padding: 24rpx 32rpx;
  padding-bottom: calc(24rpx + env(safe-area-inset-bottom));
  display: flex;
  gap: 20rpx;
  box-shadow: 0 -4rpx 24rpx rgba(0, 0, 0, 0.06);
  z-index: 49;
}

.action-btn {
  flex: 1;
  height: 80rpx;
  border-radius: $radius-sm;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 28rpx;
  font-weight: 600;

  &:active {
    opacity: 0.85;
  }
}

.btn-primary {
  background: $brand-primary;
  color: #fff;
  flex: 2;
}

.btn-success {
  background: $color-success;
  color: #fff;
}

.btn-outline {
  background: $bg-card;
  color: $brand-primary;
  border: 2rpx solid $brand-primary;
}
</style>
