<template>
  <view class="dp-page">
    <!-- 渐变标题头（橙）+ KPI -->
    <view class="grad-head">
      <view class="decor"></view>
      <view class="g-title">保证金</view>
      <view class="g-sub">余额 ¥{{ formatMoney(summary.totalBalance) }}</view>

      <!-- KPI 卡片 -->
      <view class="kpi-row">
        <view class="kpi-main">
          <text class="kpi-label">可用余额</text>
          <text class="kpi-value">¥{{ formatMoney(summary.totalBalance) }}</text>
        </view>
        <view class="kpi-divider"></view>
        <view class="kpi-mini">
          <text class="km-value">¥{{ formatMoney(summary.totalAmount) }}</text>
          <text class="km-label">保证金总额</text>
        </view>
        <view class="kpi-mini">
          <text class="km-value">{{ summary.totalCount || 0 }}</text>
          <text class="km-label">笔</text>
        </view>
      </view>
    </view>

    <!-- 胶囊筛选 -->
    <scroll-view scroll-x class="filters" :show-scrollbar="false">
      <view class="filters-inner">
        <view
          v-for="tab in tabs"
          :key="tab.key"
          :class="['filter', { on: currentTab === tab.key }]"
          @click="switchTab(tab.key)"
        >
          <text>{{ tab.label }}</text>
          <view v-if="tab.count > 0" class="filter-badge">
            <text>{{ tab.count }}</text>
          </view>
        </view>
      </view>
    </scroll-view>

    <!-- 列表 -->
    <view class="dp-list">
      <view v-if="loading" class="empty"><text class="empty-text">加载中...</text></view>
      <view v-else-if="filteredList.length === 0" class="empty">
        <AppIcon name="deposit" color="#C7C7CC" :size="80" />
        <text class="empty-text">暂无保证金记录</text>
      </view>

      <view class="list-card" v-if="filteredList.length > 0">
        <view
          v-for="item in filteredList"
          :key="item.id"
          class="li-item"
          @click="goDetail(item)"
        >
          <view class="li-ico" :style="{ background: iconBg(item.status) }">
            <AppIcon name="deposit" color="#1C1C1E" :size="36" />
          </view>
          <view class="li-txt">
            <text class="li-t">{{ item.feeItemName || item.depositType || '保证金' }}</text>
            <text class="li-s">{{ item.depositNo }}{{ item.contractNo ? ' · ' + item.contractNo : '' }}</text>
            <text class="li-s2">余额 ¥{{ formatMoney(item.balance) }} · 总额 ¥{{ formatMoney(item.totalAmount) }}</text>
          </view>
          <view class="li-right">
            <view :class="['badge', 'badge--' + getStatusType(item.status)]">
              <text>{{ getStatusText(item.status) }}</text>
            </view>
            <AppIcon name="arrowRight" color="#C7C7CC" :size="28" />
          </view>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { getMyDeposits, getDepositSummary } from '@/api/deposit'
import { useUserStore } from '@/stores/user'
// StatusTag 已用内置 badge 替代

const userStore = useUserStore()

const loading = ref(false)
const list = ref([])
const summary = ref({ totalBalance: 0, totalAmount: 0, totalCount: 0 })
const currentTab = ref('ALL')

const tabs = [
  { key: 'ALL', label: '全部', count: 0 },
  { key: 'PENDING', label: '待收', count: 0 },
  { key: 'COLLECTED', label: '已收', count: 0 },
  { key: 'DEDUCTING', label: '扣款中', count: 0 },
  { key: 'REFUNDED', label: '已退', count: 0 }
]

const filteredList = computed(() => {
  if (currentTab.value === 'ALL') return list.value
  return list.value.filter(item => item.status === currentTab.value)
})

function formatMoney(val) {
  const n = Number(val) || 0
  return n.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

function switchTab(key) {
  currentTab.value = key
}

function getStatusTag(status) {
  const map = {
    PENDING: 'warning',
    COLLECTED: 'success',
    DEDUCTING: 'warning',
    REFUNDING: 'warning',
    REFUNDED: 'info',
    CLOSED: 'default'
  }
  return map[status] || 'default'
}

function getStatusText(status) {
  const map = {
    PENDING: '待收',
    COLLECTED: '已收',
    DEDUCTING: '扣款中',
    REFUNDING: '退款中',
    REFUNDED: '已退',
    CLOSED: '已结清'
  }
  return map[status] || status
}

// 状态 → 徽章类型
function getStatusType(status) {
  const map = {
    PENDING: 'warning',
    COLLECTED: 'success',
    DEDUCTING: 'warning',
    REFUNDING: 'warning',
    REFUNDED: 'info',
    CLOSED: 'info'
  }
  return map[status] || 'info'
}

// 图标软背景
function iconBg(status) {
  if (status === 'COLLECTED') return '#FFF1E0'
  if (status === 'REFUNDED' || status === 'CLOSED') return '#F2F4F8'
  return '#FFF1E0'
}

async function loadSummary() {
  try {
    const res = await getDepositSummary()
    const data = res.data || {}
    const total = data.total || {}
    const statusSummary = data.statusSummary || []

    let totalBalance = 0
    const tabCounts = {}
    statusSummary.forEach(item => {
      const b = item.balance || 0
      totalBalance += Number(b)
      tabCounts[item.status] = item.count || 0
    })

    summary.value = {
      totalBalance,
      totalAmount: total.totalAmount || 0,
      totalCount: total.totalCount || 0
    }

    // 更新 tab 数量
    let allCount = 0
    statusSummary.forEach(item => {
      const idx = tabs.findIndex(t => t.key === item.status)
      if (idx >= 0) tabs[idx].count = item.count || 0
      allCount += (item.count || 0)
    })
    const allIdx = tabs.findIndex(t => t.key === 'ALL')
    if (allIdx >= 0) tabs[allIdx].count = allCount
  } catch (e) {
    console.error('加载统计失败', e)
  }
}

async function loadList() {
  loading.value = true
  try {
    const merchantId = userStore.merchantId
    const res = await getMyDeposits({ merchantId, pageNum: 1, pageSize: 100 })
    list.value = res.data?.records || []
  } catch (e) {
    console.error('加载保证金列表失败', e)
  } finally {
    loading.value = false
  }
}

function goDetail(item) {
  uni.navigateTo({ url: '/pagesBusiness/deposit/detail?id=' + item.id })
}

onMounted(() => {
  loadSummary()
  loadList()
})

onShow(() => {
  loadSummary()
  loadList()
})
</script>

<style lang="scss" scoped>
.dp-page {
  min-height: 100vh;
  background: #F4F6FB;
}

/* 渐变标题头（橙） */
.grad-head {
  position: relative;
  background: linear-gradient(160deg, #34D399 0%, #10B981 100%);
  padding: 32rpx 36rpx 40rpx;
  border-radius: 0 0 52rpx 52rpx;
  overflow: hidden;
}
.decor {
  position: absolute;
  top: -120rpx; right: -80rpx;
  width: 320rpx; height: 320rpx;
  background: radial-gradient(circle, rgba(255,255,255,0.16), transparent 70%);
  border-radius: 50%;
}
.g-title {
  font-size: 42rpx;
  font-weight: 800;
  color: #fff;
  position: relative;
  z-index: 2;
}
.g-sub {
  font-size: 24rpx;
  color: rgba(255,255,255,0.9);
  margin-top: 10rpx;
  position: relative;
  z-index: 2;
}

/* KPI 区（嵌入头部） */
.kpi-row {
  margin-top: 28rpx;
  background: rgba(255,255,255,0.22);
  border-radius: 28rpx;
  padding: 28rpx 24rpx;
  display: flex;
  align-items: center;
  position: relative;
  z-index: 2;
}
.kpi-main {
  flex: 1.2;
}
.kpi-label {
  display: block;
  font-size: 22rpx;
  color: rgba(255,255,255,0.85);
}
.kpi-value {
  display: block;
  font-size: 40rpx;
  font-weight: 800;
  color: #fff;
  margin-top: 6rpx;
}
.kpi-divider {
  width: 1rpx;
  height: 64rpx;
  background: rgba(255,255,255,0.3);
  margin: 0 20rpx;
}
.kpi-mini {
  flex: 1;
  text-align: center;
}
.km-value {
  display: block;
  font-size: 28rpx;
  font-weight: 700;
  color: #fff;
}
.km-label {
  display: block;
  font-size: 20rpx;
  color: rgba(255,255,255,0.8);
  margin-top: 4rpx;
}

/* 胶囊筛选 */
.filters {
  white-space: nowrap;
  padding: 24rpx 28rpx 16rpx;
  flex-shrink: 0;
}
.filters-inner {
  display: inline-flex;
  gap: 18rpx;
}
.filter {
  display: inline-flex;
  align-items: center;
  gap: 8rpx;
  padding: 14rpx 30rpx;
  border-radius: 36rpx;
  font-size: 26rpx;
  color: #6E7585;
  background: #fff;
  box-shadow: 0 4rpx 12rpx rgba(28,34,48,0.05);
  flex-shrink: 0;
}
.filter.on {
  background: #10B981;
  color: #fff;
  font-weight: 600;
}
.filter-badge {
  min-width: 30rpx;
  height: 30rpx;
  border-radius: 16rpx;
  background: #FFEEEE;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 0 8rpx;
}
.filter-badge text {
  font-size: 20rpx;
  color: #F5483B;
  line-height: 1;
}
.filter.on .filter-badge {
  background: rgba(255,255,255,0.3);
}
.filter.on .filter-badge text {
  color: #fff;
}

/* 列表区 */
.dp-list {
  padding: 0 28rpx 28rpx;
}

.list-card {
  background: #fff;
  border-radius: 32rpx;
  padding: 8rpx 28rpx;
  box-shadow: 0 8rpx 28rpx rgba(28,34,48,0.05);
}
.li-item {
  display: flex;
  align-items: center;
  gap: 22rpx;
  padding: 26rpx 0;
  border-bottom: 1rpx solid #F2F4F8;
}
.li-item:last-child {
  border-bottom: none;
}
.li-ico {
  width: 76rpx; height: 76rpx;
  border-radius: 22rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}
.li-emoji {
  font-size: 36rpx;
}
.li-txt {
  flex: 1;
  min-width: 0;
}
.li-t {
  display: block;
  font-size: 28rpx;
  font-weight: 600;
  color: #1A1F36;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.li-s {
  display: block;
  font-size: 24rpx;
  color: #9AA3B2;
  margin-top: 6rpx;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.li-s2 {
  display: block;
  font-size: 22rpx;
  color: #B8BFCC;
  margin-top: 4rpx;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.li-right {
  text-align: right;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 10rpx;
}
.li-arrow {
  font-size: 32rpx;
  color: #B8BFCC;
  line-height: 1;
}

/* 状态徽章 */
.badge {
  display: inline-block;
  padding: 5rpx 18rpx;
  border-radius: 20rpx;
  font-size: 22rpx;
  font-weight: 600;
}
.badge--primary { background: #EBF3FF; color: #3B6FE0; }
.badge--success { background: #EAFBEF; color: #33A45E; }
.badge--warning { background: #FFF1E0; color: #FA8C16; }
.badge--danger { background: #FFEEEE; color: #F5483B; }
.badge--info { background: #F2F4F8; color: #6E7585; }

/* 空状态 */
.empty {
  text-align: center;
  padding: 140rpx 0;
}
.empty-icon {
  font-size: 96rpx;
  display: block;
}
.empty-text {
  font-size: 28rpx;
  color: #9AA3B2;
  display: block;
  margin-top: 20rpx;
}
</style>
