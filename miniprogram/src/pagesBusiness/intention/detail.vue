<template>
  <view class="detail-page">
    <!-- 加载状态 -->
    <view v-if="loading" class="page-loading">
      <view class="loading-spinner"></view>
      <text class="loading-text">加载中...</text>
    </view>

    <!-- 内容 -->
    <template v-else>
      <!-- 青渐变状态头 -->
      <view class="grad-head" :style="{ paddingTop: (statusBarPx + 12) + 'px' }">
        <view class="decor"></view>
        <view class="g-top">
          <view class="g-back" @tap="goBack">
            <AppIcon name="arrowLeft" color="#FFFFFF" :size="40" />
          </view>
          <text class="g-title">意向详情</text>
          <view class="g-placeholder"></view>
        </view>
        <view class="g-body">
          <view class="g-brand-row">
            <view class="g-avatar">
              <text>{{ (detail.brandName || '?').charAt(0) }}</text>
            </view>
            <view class="g-brand-info">
              <text class="g-name">{{ detail.brandName || '未知品牌' }}</text>
              <text class="g-no">{{ detail.intentionNo || '' }}</text>
            </view>
          </view>
          <view class="g-meta">
            <view :class="['badge', 'badge--' + getStatusType(detail.intentionStatus)]">
              <text>{{ getStatusLabel(detail.intentionStatus) }}</text>
            </view>
            <text v-if="detail.assetName" class="g-sub">{{ detail.assetName }}</text>
          </view>
        </view>
      </view>

      <scroll-view scroll-y class="detail-scroll">
        <!-- 基本信息 -->
        <view class="sec">
          <view class="sec-head">
            <view class="sec-bar"></view>
            <text class="sec-title">基本信息</text>
          </view>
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
              <text class="info-key">收费主体</text>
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
        </view>

        <!-- 租赁条件 -->
        <view class="sec">
          <view class="sec-head">
            <view class="sec-bar"></view>
            <text class="sec-title">租赁条件</text>
          </view>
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
        </view>

        <!-- 意向金信息 -->
        <view v-if="detail.depositAmount" class="sec">
          <view class="sec-head">
            <view class="sec-bar"></view>
            <text class="sec-title">意向金</text>
          </view>
          <view class="info-card">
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
                <view :class="['mini-badge', 'mb-' + getDepositType(detail.intentionDepositStatus)]">
                  <text>{{ getDepositLabel(detail.intentionDepositStatus) }}</text>
                </view>
              </view>
            </view>
            <view v-if="detail.depositDueDate" class="info-row">
              <text class="info-key">缴纳截止</text>
              <text class="info-val">{{ formatDate(detail.depositDueDate) }}</text>
            </view>
          </view>
        </view>

        <!-- 确认状态 -->
        <view v-if="detail.confirmationStatus" class="sec">
          <view class="sec-head">
            <view class="sec-bar"></view>
            <text class="sec-title">确认状态</text>
          </view>
          <view class="info-card">
            <view class="info-row">
              <text class="info-key">确认编号</text>
              <text class="info-val">{{ detail.confirmationNo || '-' }}</text>
            </view>
            <view class="info-row">
              <text class="info-key">确认状态</text>
              <view class="info-val">
                <view :class="['mini-badge', 'mb-' + getConfirmType(detail.confirmationStatus)]">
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
        </view>

        <view class="bottom-spacer"></view>
      </scroll-view>

      <!-- 底部操作栏 -->
      <view class="bottom-actions">
        <view class="action-btn btn-outline" @tap="onAddFollowUp">
          <text>录跟进</text>
        </view>
        <view class="action-btn btn-primary" @tap="onConvertContract">
          <text>转合同</text>
        </view>
      </view>
    </template>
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

// 状态栏高度（用于渐变头安全区）
var statusBarPx = ref(0)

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

// 初始化状态栏高度
;(function initStatusBar() {
  try {
    var sysInfo = uni.getSystemInfoSync()
    statusBarPx.value = sysInfo.statusBarHeight || 0
  } catch (e) {}
})()

function goBack() {
  uni.navigateBack()
}

// 底部操作：录跟进 / 转合同（轻量入口，具体页面尚未提供时给提示）
function onAddFollowUp() {
  uni.showToast({ title: '跟进记录入口开发中', icon: 'none' })
}
function onConvertContract() {
  uni.showToast({ title: '转合同入口开发中', icon: 'none' })
}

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
  background: #F4F6FB;
  display: flex;
  flex-direction: column;
}

/* 加载 */
.page-loading {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 16rpx;
}
.loading-spinner {
  width: 56rpx; height: 56rpx;
  border: 4rpx solid #E5E8EE;
  border-top-color: #13C2C2;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}
@keyframes spin { to { transform: rotate(360deg); } }
.loading-text {
  font-size: 26rpx;
  color: #9AA3B2;
}

/* 青渐变状态头 */
.grad-head {
  position: relative;
  background: linear-gradient(160deg, #36CFC9 0%, #13C2C2 100%);
  padding-bottom: 48rpx;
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
.g-brand-row {
  display: flex;
  align-items: center;
  gap: 20rpx;
}
.g-avatar {
  width: 88rpx; height: 88rpx;
  border-radius: 26rpx;
  background: rgba(255,255,255,0.3);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  font-size: 40rpx;
  font-weight: 700;
  color: #fff;
}
.g-brand-info {
  flex: 1;
  min-width: 0;
}
.g-name {
  display: block;
  font-size: 38rpx;
  font-weight: 800;
  color: #fff;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.g-no {
  display: block;
  font-size: 22rpx;
  color: rgba(255,255,255,0.85);
  margin-top: 6rpx;
}
.g-meta {
  display: flex;
  align-items: center;
  gap: 16rpx;
  margin-top: 20rpx;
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
  display: flex;
  align-items: center;
  justify-content: flex-end;
}
.text-danger { color: #F5483B !important; }

/* 优先级 */
.priority {
  display: flex;
  align-items: center;
  gap: 8rpx;
  font-size: 24rpx;
  font-weight: 600;
}
.priority-dot {
  width: 14rpx;
  height: 14rpx;
  border-radius: 50%;
}
.priority-high .priority-dot { background: #F5483B; }
.priority-high { color: #F5483B; }
.priority-medium .priority-dot { background: #FA8C16; }
.priority-medium { color: #FA8C16; }
.priority-low .priority-dot { background: #33A45E; }
.priority-low { color: #33A45E; }

/* 行内小徽章 */
.mini-badge {
  display: inline-flex;
  align-items: center;
  padding: 4rpx 14rpx;
  border-radius: 12rpx;
  font-size: 22rpx;
  font-weight: 600;
}
.mb-success { background: #EAFBEF; color: #33A45E; }
.mb-warning { background: #FFF1E0; color: #FA8C16; }
.mb-danger { background: #FFEEEE; color: #F5483B; }
.mb-info { background: #F2F4F8; color: #6E7585; }
.mb-primary { background: #EBF3FF; color: #3B6FE0; }

/* 底部间距 */
.bottom-spacer {
  height: 200rpx;
}

/* 底部操作栏 */
.bottom-actions {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  background: #fff;
  padding: 18rpx 28rpx;
  padding-bottom: calc(18rpx + env(safe-area-inset-bottom));
  display: flex;
  gap: 18rpx;
  box-shadow: 0 -4rpx 24rpx rgba(28,34,48,0.06);
  border-top: 1rpx solid #F2F4F8;
  z-index: 49;
}
.action-btn {
  flex: 1;
  height: 92rpx;
  border-radius: 14rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 28rpx;
  font-weight: 600;
}
.action-btn:active {
  opacity: 0.85;
}
.btn-primary {
  background: linear-gradient(135deg, #36CFC9, #13C2C2);
  color: #fff;
  flex: 2;
  box-shadow: 0 8rpx 20rpx rgba(19,194,194,0.28);
}
.btn-outline {
  background: #fff;
  color: #13C2C2;
  border: 2rpx solid #13C2C2;
  box-sizing: border-box;
}
</style>
