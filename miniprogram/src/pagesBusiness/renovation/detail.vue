<template>
  <view class="detail-page">
    <!-- 青渐变状态头 -->
    <view class="grad-head" :style="{ paddingTop: (statusBarPx + 12) + 'px' }">
      <view class="decor"></view>
      <view class="g-top">
        <view class="g-back" @tap="goBack">
          <AppIcon name="arrowLeft" color="#FFFFFF" :size="40" />
        </view>
        <text class="g-title">筹备详情</text>
        <view class="g-placeholder"></view>
      </view>
      <view class="g-body">
        <text class="g-name">{{ info.merchantName || '筹备详情' }}</text>
        <view class="g-meta">
          <view :class="['badge', 'badge--' + getStatusType(info.status)]">
            <text>{{ getStatusLabel(info.status) }}</text>
          </view>
          <text v-if="info.shopName" class="g-sub">{{ info.shopName }}</text>
        </view>
      </view>

      <!-- 进度条 -->
      <view class="g-progress">
        <view class="gp-track">
          <view class="gp-fill" :style="{ width: ((stepIndex + 1) / steps.length * 100) + '%' }"></view>
        </view>
        <view class="gp-steps">
          <view
            v-for="(step, idx) in steps"
            :key="idx"
            class="gp-step"
            :class="{ done: idx <= stepIndex }"
          >
            <view class="gp-dot">
              <AppIcon v-if="idx <= stepIndex" name="check" color="#13C2C2" :size="24" />
            </view>
            <text class="gp-label">{{ step }}</text>
          </view>
        </view>
      </view>
    </view>

    <!-- 内容滚动 -->
    <scroll-view scroll-y class="detail-scroll" :style="{ height: scrollHeight + 'px' }">
      <!-- 基本信息 -->
      <view class="sec">
        <view class="sec-head">
          <view class="sec-bar"></view>
          <text class="sec-title">基本信息</text>
        </view>
        <view class="info-card">
          <view class="info-row">
            <text class="info-key">合同编号</text>
            <text class="info-val">{{ info.contractNo || '-' }}</text>
          </view>
          <view class="info-row">
            <text class="info-key">装修类型</text>
            <text class="info-val">{{ getRenovationTypeLabel(info.renovationType) }}</text>
          </view>
          <view class="info-row">
            <text class="info-key">申请日期</text>
            <text class="info-val">{{ formatDate(info.applyDate) }}</text>
          </view>
          <view class="info-row">
            <text class="info-key">计划完工</text>
            <text class="info-val">{{ formatDate(info.plannedEndDate) }}</text>
          </view>
          <view class="info-row">
            <text class="info-key">实际开业</text>
            <text class="info-val">{{ formatDate(info.openingDate) || '待定' }}</text>
          </view>
          <view class="info-row">
            <text class="info-key">装修负责人</text>
            <text class="info-val">{{ info.renovationManager || '-' }}</text>
          </view>
        </view>
      </view>

      <!-- 备注 -->
      <view v-if="info.remark" class="sec">
        <view class="sec-head">
          <view class="sec-bar"></view>
          <text class="sec-title">备注</text>
        </view>
        <view class="info-card">
          <text class="desc-text">{{ info.remark }}</text>
        </view>
      </view>

      <!-- 装修费用 -->
      <view class="sec">
        <view class="sec-head">
          <view class="sec-bar"></view>
          <text class="sec-title">装修费用</text>
          <text class="sec-total" v-if="fees.length > 0">合计 ¥{{ getTotalFee() }}</text>
        </view>
        <view v-if="fees.length === 0" class="empty-card">
          <text>暂无费用记录</text>
        </view>
        <view v-else class="info-card fee-card">
          <view v-for="fee in fees" :key="fee.id" class="fee-item">
            <view class="fee-left">
              <text class="fee-name">{{ fee.feeItemName || '-' }}</text>
              <text class="fee-time">{{ formatDate(fee.createTime) }}</text>
            </view>
            <text class="fee-amount">¥{{ formatMoney(fee.amount) }}</text>
          </view>
        </view>
      </view>

      <!-- 施工进度时间线 -->
      <view class="sec">
        <view class="sec-head">
          <view class="sec-bar"></view>
          <text class="sec-title">施工进度</text>
        </view>
        <view v-if="progress.length === 0" class="empty-card">
          <text>暂无进度记录</text>
        </view>
        <view v-else class="info-card tl-card">
          <view v-for="(item, idx) in progress" :key="item.id || idx" class="tl-item">
            <view class="tl-left">
              <view class="tl-dot" :class="{ first: idx === 0 }"></view>
              <view v-if="idx < progress.length - 1" class="tl-line"></view>
            </view>
            <view class="tl-content">
              <view class="tl-header">
                <text class="tl-type">{{ item.progressType || '进度更新' }}</text>
                <text class="tl-time">{{ formatDate(item.createTime) }}</text>
              </view>
              <text class="tl-desc">{{ item.description || '-' }}</text>
              <view v-if="item.attachments && item.attachments.length > 0" class="tl-photos">
                <image
                  v-for="(photo, pIdx) in item.attachments"
                  :key="pIdx"
                  :src="resolveImageUrl(photo)"
                  class="tl-photo"
                  mode="aspectFill"
                  @tap="previewImage(photo, item.attachments)"
                />
              </view>
            </view>
          </view>
        </view>
      </view>

      <view class="bottom-spacer"></view>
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

// 状态栏高度
var statusBarPx = ref(0)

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

function goBack() {
  uni.navigateBack()
}

onLoad(function(query) {
  id.value = query.id
  loadDetail()
})

onMounted(function() {
  var sysInfo = uni.getSystemInfoSync()
  statusBarPx.value = sysInfo.statusBarHeight || 0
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
.detail-page {
  min-height: 100vh;
  background: #F4F6FB;
  display: flex;
  flex-direction: column;
}

/* 青渐变状态头 */
.grad-head {
  position: relative;
  background: linear-gradient(160deg, #36CFC9 0%, #13C2C2 100%);
  padding-bottom: 40rpx;
  border-radius: 0 0 44rpx 44rpx;
  overflow: hidden;
  flex-shrink: 0;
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
.g-name {
  display: block;
  font-size: 40rpx;
  font-weight: 800;
  color: #fff;
  line-height: 1.3;
}
.g-meta {
  display: flex;
  align-items: center;
  gap: 16rpx;
  margin-top: 16rpx;
}
.g-sub {
  font-size: 24rpx;
  color: rgba(255,255,255,0.9);
}

/* 状态徽章 */
.badge {
  display: inline-block;
  padding: 6rpx 20rpx;
  border-radius: 20rpx;
  font-size: 24rpx;
  font-weight: 600;
}
.badge--success { background: #EAFBEF; color: #33A45E; }
.badge--primary { background: rgba(255,255,255,0.92); color: #13C2C2; }
.badge--danger { background: #FFEEEE; color: #F5483B; }
.badge--warning { background: #FFF1E0; color: #FA8C16; }
.badge--info { background: rgba(255,255,255,0.28); color: #fff; }

/* 进度条 */
.g-progress {
  margin: 28rpx 36rpx 0;
  position: relative;
  z-index: 2;
}
.gp-track {
  height: 8rpx;
  background: rgba(255,255,255,0.3);
  border-radius: 4rpx;
  overflow: hidden;
}
.gp-fill {
  height: 100%;
  background: #fff;
  border-radius: 4rpx;
  transition: width 0.3s;
}
.gp-steps {
  display: flex;
  justify-content: space-between;
  margin-top: 16rpx;
}
.gp-step {
  display: flex;
  flex-direction: column;
  align-items: center;
  flex: 1;
}
.gp-dot {
  width: 32rpx; height: 32rpx;
  border-radius: 50%;
  background: rgba(255,255,255,0.3);
  border: 2rpx solid rgba(255,255,255,0.4);
  display: flex;
  align-items: center;
  justify-content: center;
}
.gp-step.done .gp-dot {
  background: #fff;
  border-color: #fff;
}
.gp-check {
  font-size: 20rpx;
  color: #13C2C2;
  font-weight: 700;
}
.gp-label {
  font-size: 20rpx;
  color: rgba(255,255,255,0.75);
  margin-top: 6rpx;
}
.gp-step.done .gp-label {
  color: #fff;
  font-weight: 600;
}

/* 滚动 */
.detail-scroll {
  flex: 1;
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
  background: #13C2C2;
  border-radius: 6rpx;
  margin-right: 14rpx;
}
.sec-title {
  font-size: 32rpx;
  font-weight: 700;
  color: #1A1F36;
  flex: 1;
}
.sec-total {
  font-size: 28rpx;
  color: #F5483B;
  font-weight: 700;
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
  flex: 1;
  text-align: right;
  font-weight: 500;
}

/* 描述 */
.desc-text {
  display: block;
  font-size: 28rpx;
  color: #5A6273;
  line-height: 1.7;
  padding: 20rpx 0;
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

/* 费用卡 */
.fee-card {
  padding: 8rpx 28rpx;
}
.fee-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 22rpx 0;
}
.fee-item:not(:last-child) {
  border-bottom: 1rpx solid #F6F7F9;
}
.fee-left {
  flex: 1;
  min-width: 0;
}
.fee-name {
  font-size: 28rpx;
  color: #1A1F36;
  display: block;
  font-weight: 500;
}
.fee-time {
  font-size: 22rpx;
  color: #B8BFCC;
  display: block;
  margin-top: 6rpx;
}
.fee-amount {
  font-size: 30rpx;
  color: #F5483B;
  font-weight: 700;
  flex-shrink: 0;
}

/* 时间线卡 */
.tl-card {
  padding: 28rpx;
}
.tl-item {
  display: flex;
  position: relative;
  padding-bottom: 32rpx;
  padding-left: 32rpx;
}
.tl-item:last-child {
  padding-bottom: 0;
}
.tl-left {
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  width: 32rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
}
.tl-dot {
  width: 16rpx;
  height: 16rpx;
  border-radius: 50%;
  background: #E5E8EE;
  margin-top: 8rpx;
  flex-shrink: 0;
  z-index: 1;
}
.tl-dot.first {
  background: #13C2C2;
}
.tl-line {
  width: 2rpx;
  flex: 1;
  background: #E5E8EE;
  margin-top: 6rpx;
  min-height: 20rpx;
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
  color: #1A1F36;
  font-weight: 600;
}
.tl-time {
  font-size: 22rpx;
  color: #B8BFCC;
}
.tl-desc {
  font-size: 26rpx;
  color: #5A6273;
  line-height: 1.6;
}
.tl-photos {
  display: flex;
  gap: 12rpx;
  margin-top: 14rpx;
  flex-wrap: wrap;
}
.tl-photo {
  width: 120rpx;
  height: 120rpx;
  border-radius: 16rpx;
  background: #F2F4F8;
}

/* 底部间距 */
.bottom-spacer {
  height: 48rpx;
}
</style>
