<template>
  <view class="deposit-page">
    <!-- KPI 卡片 -->
    <view class="kpi-cards">
      <view class="kpi-card kpi-card--balance">
        <view class="kpi-label">可用余额</view>
        <view class="kpi-value">¥{{ formatMoney(summary.totalBalance) }}</view>
      </view>
      <view class="kpi-right">
        <view class="kpi-mini">
          <view class="kpi-mini__value">¥{{ formatMoney(summary.totalAmount) }}</view>
          <view class="kpi-mini__label">保证金总额</view>
        </view>
        <view class="kpi-mini">
          <view class="kpi-mini__value">{{ summary.totalCount || 0 }}</view>
          <view class="kpi-mini__label">笔</view>
        </view>
      </view>
    </view>

    <!-- Tab 筛选 -->
    <view class="filter-tabs">
      <view
        v-for="tab in tabs"
        :key="tab.key"
        :class="['filter-tab', { 'filter-tab--active': currentTab === tab.key }]"
        @click="switchTab(tab.key)"
      >
        <text>{{ tab.label }}</text>
        <view v-if="tab.count > 0" class="filter-tab__badge">
          <text>{{ tab.count }}</text>
        </view>
      </view>
    </view>

    <!-- 列表 -->
    <view class="list-area">
      <view v-if="loading" class="loading-wrap">
        <text class="loading-text">加载中...</text>
      </view>
      <view v-else-if="list.length === 0" class="empty-wrap">
        <text class="empty-text">暂无保证金记录</text>
      </view>
      <view v-else>
        <view
          v-for="item in list"
          :key="item.id"
          class="deposit-card"
          @click="goDetail(item)"
        >
          <view class="deposit-card__header">
            <view class="deposit-card__title">
              <text>{{ item.feeItemName || item.depositType || '保证金' }}</text>
            </view>
            <StatusTag :status="getStatusTag(item.status)" :text="getStatusText(item.status)" />
          </view>
          <view class="deposit-card__info">
            <view class="deposit-card__row">
              <text class="label">编号：</text>
              <text>{{ item.depositNo }}</text>
            </view>
            <view class="deposit-card__row" v-if="item.contractNo">
              <text class="label">关联合同：</text>
              <text>{{ item.contractNo }}</text>
            </view>
          </view>
          <view class="deposit-card__footer">
            <view class="deposit-card__amount">
              <text class="deposit-card__balance">¥{{ formatMoney(item.balance) }}</text>
              <text class="deposit-card__total">总额 ¥{{ formatMoney(item.totalAmount) }}</text>
            </view>
            <view class="deposit-card__arrow">></view>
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
import StatusTag from '@/components/StatusTag/index.vue'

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
.deposit-page {
  min-height: 100vh;
  background: $bg-page;
  padding: 0 24rpx 32rpx;
}

.kpi-cards {
  display: flex;
  align-items: center;
  background: linear-gradient(135deg, #155DFC 0%, #193CB8 100%);
  border-radius: 24rpx;
  padding: 32rpx;
  margin-bottom: 24rpx;
  box-shadow: 0 4rpx 16rpx rgba(21, 93, 252, 0.3);
}

.kpi-card--balance {
  flex: 1;
  .kpi-label {
    font-size: 24rpx;
    color: rgba(255, 255, 255, 0.75);
    margin-bottom: 8rpx;
  }
  .kpi-value {
    font-size: 44rpx;
    font-weight: bold;
    color: #FFFFFF;
  }
}

.kpi-right {
  display: flex;
  flex-direction: column;
  gap: 16rpx;
  border-left: 1rpx solid rgba(255, 255, 255, 0.2);
  padding-left: 24rpx;
  margin-left: 24rpx;
}

.kpi-mini {
  text-align: right;
  &__value {
    font-size: 28rpx;
    font-weight: 600;
    color: #FFFFFF;
  }
  &__label {
    font-size: 20rpx;
    color: rgba(255, 255, 255, 0.65);
    margin-top: 2rpx;
  }
}

.filter-tabs {
  display: flex;
  gap: 12rpx;
  padding: 16rpx 0;
  overflow-x: auto;
  -webkit-overflow-scrolling: touch;
}

.filter-tab {
  display: flex;
  align-items: center;
  gap: 8rpx;
  padding: 12rpx 24rpx;
  border-radius: 999rpx;
  background: #F1F5F9;
  white-space: nowrap;
  font-size: 26rpx;
  color: $text-secondary;
  transition: all 0.2s;
  flex-shrink: 0;

  &--active {
    background: #1D293D;
    color: #FFFFFF;
  }

  &__badge {
    background: $brand-primary;
    border-radius: 999rpx;
    padding: 2rpx 10rpx;
    font-size: 18rpx;
    color: #FFFFFF;
  }

  &--active &__badge {
    background: rgba(255, 255, 255, 0.25);
  }
}

.list-area {
  flex: 1;
}

.loading-wrap,
.empty-wrap {
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 80rpx 0;

  .loading-text,
  .empty-text {
    font-size: 26rpx;
    color: $text-muted;
  }
}

.deposit-card {
  background: #FFFFFF;
  border-radius: 20rpx;
  padding: 28rpx;
  margin-bottom: 20rpx;
  box-shadow: 0 2rpx 8rpx rgba(0, 0, 0, 0.06);

  &__header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 16rpx;
  }

  &__title {
    font-size: 30rpx;
    font-weight: 600;
    color: $text-primary;
  }

  &__info {
    margin-bottom: 16rpx;
  }

  &__row {
    display: flex;
    font-size: 24rpx;
    color: $text-secondary;
    margin-bottom: 6rpx;

    .label {
      color: $text-muted;
      margin-right: 4rpx;
    }
  }

  &__footer {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding-top: 16rpx;
    border-top: 1rpx solid #F1F5F9;
  }

  &__amount {
    display: flex;
    flex-direction: column;
    gap: 4rpx;
  }

  &__balance {
    font-size: 34rpx;
    font-weight: bold;
    color: $color-success;
  }

  &__total {
    font-size: 22rpx;
    color: $text-muted;
  }

  &__arrow {
    font-size: 28rpx;
    color: $text-muted;
  }
}
</style>
