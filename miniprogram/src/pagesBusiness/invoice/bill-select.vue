<template>
  <view class="bill-select-page">
    <!-- 筛选标签 -->
    <scroll-view scroll-x class="filter-tabs">
      <view
        v-for="tab in statusTabs"
        :key="tab.key"
        class="filter-tab"
        :class="{ active: activeStatus === tab.key }"
        @tap="switchStatus(tab.key)"
      >
        <text>{{ tab.label }}</text>
      </view>
    </scroll-view>

    <!-- 账单列表 -->
    <scroll-view
      scroll-y
      class="bill-list"
      :style="{ height: scrollHeight + 'px' }"
      @scrolltolower="loadMore"
    >
      <!-- 账单卡片 -->
      <view
        v-for="item in billList"
        :key="item.id"
        class="bill-card"
        @tap="toggleSelect(item)"
      >
        <view class="bill-header">
          <view class="bill-info">
            <text class="bill-merchant">{{ item.merchantName || '-' }}</text>
            <text class="bill-no">{{ item.billNo || item.periodNo }}</text>
          </view>
          <view class="bill-check" :class="{ checked: isItemSelected(item.id) }">
            <text v-if="isItemSelected(item.id)" class="check-icon">&#10003;</text>
          </view>
        </view>

        <view class="bill-body">
          <view class="bill-amount-row">
            <view class="bill-amount-item">
              <text class="amount-label">账单金额</text>
              <text class="amount-value">¥{{ formatMoney(item.planAmount) }}</text>
            </view>
            <view class="bill-amount-item">
              <text class="amount-label">已付金额</text>
              <text class="amount-value paid">¥{{ formatMoney(item.paidAmount || 0) }}</text>
            </view>
          </view>
          <view class="bill-date">
            <text>到期日：{{ formatDate(item.dueDate) }}</text>
          </view>
        </view>
      </view>

      <!-- 加载更多 -->
      <view v-if="loading" class="loading-tip">
        <text>加载中...</text>
      </view>
      <view v-if="!loading && noMore && billList.length > 0" class="loading-tip">
        <text>没有更多了</text>
      </view>
      <view v-if="!loading && billList.length === 0" class="empty-tip">
        <text>暂无可开票账单</text>
      </view>
    </scroll-view>

    <!-- 底部操作栏 -->
    <view class="bottom-bar">
      <view class="selected-info">
        <text class="selected-count">已选 {{ selectedIds.length }} 笔</text>
        <text class="selected-amount">¥{{ formatMoney(selectedAmount) }}</text>
      </view>
      <button class="confirm-btn" :disabled="selectedIds.length === 0" @tap="handleConfirm">
        确认
      </button>
    </view>
  </view>
</template>

<script>
import { ref, reactive, computed } from 'vue'
import { getPaymentPlanPage } from '../api/paymentPlan'

export default {
  data() {
    return {
      activeStatus: 'PAID',
      loading: false,
      noMore: false,
      billList: [],
      scrollHeight: 500,
      selectedIds: [],
      selectedBillData: [],
      queryParams: {
        page: 1,
        size: 20,
        status: 'PAID'
      },
      statusTabs: [
        { key: 'PAID', label: '已付款' },
        { key: 'PARTIAL', label: '部分付款' }
      ]
    }
  },
  computed: {
    selectedAmount() {
      return this.selectedBillData.reduce((sum, bill) => {
        return sum + (bill.paidAmount || 0)
      }, 0)
    }
  },
  methods: {
    // 格式化金额
    formatMoney(amount) {
      if (!amount && amount !== 0) return '0.00'
      return Number(amount).toLocaleString('zh-CN', {
        minimumFractionDigits: 2,
        maximumFractionDigits: 2
      })
    },

    // 格式化日期
    formatDate(dateStr) {
      if (!dateStr) return '-'
      const date = new Date(dateStr)
      return date.getFullYear() + '-' +
        String(date.getMonth() + 1).padStart(2, '0') + '-' +
        String(date.getDate()).padStart(2, '0')
    },

    // 判断是否已选择
    isItemSelected(id) {
      return this.selectedIds.includes(id)
    },

    // 切换选择状态
    toggleSelect(item) {
      const index = this.selectedIds.indexOf(item.id)
      if (index > -1) {
        this.selectedIds.splice(index, 1)
        this.selectedBillData = this.selectedBillData.filter(b => b.id !== item.id)
      } else {
        this.selectedIds.push(item.id)
        this.selectedBillData.push(item)
      }
    },

    // 切换状态
    switchStatus(key) {
      this.activeStatus = key
      this.queryParams.status = key
      this.loadData()
    },

    // 加载数据
    async loadData() {
      this.loading = true
      try {
        const res = await getPaymentPlanPage(this.queryParams)
        const data = res.data

        if (data && data.records) {
          this.billList = data.records
          this.noMore = data.records.length < this.queryParams.size
        } else {
          this.billList = []
          this.noMore = true
        }
      } catch (e) {
        console.error('加载账单失败:', e)
        this.billList = []
      } finally {
        this.loading = false
      }
    },

    // 加载更多
    async loadMore() {
      if (this.loading || this.noMore) return

      this.queryParams.page++
      this.loading = true
      try {
        const res = await getPaymentPlanPage(this.queryParams)
        const data = res.data

        if (data && data.records) {
          this.billList = this.billList.concat(data.records)
          this.noMore = data.records.length < this.queryParams.size
        } else {
          this.noMore = true
        }
      } catch (e) {
        this.queryParams.page--
      } finally {
        this.loading = false
      }
    },

    // 确认选择
    handleConfirm() {
      if (this.selectedIds.length === 0) {
        uni.showToast({ title: '请至少选择一笔账单', icon: 'none' })
        return
      }

      // 返回上一页，并传递已选择的账单
      uni.navigateBack()
    }
  },
  onLoad(options) {
    // 获取已选择的账单ID
    if (options.selected) {
      try {
        const selected = JSON.parse(options.selected)
        this.selectedIds = selected
      } catch (e) {
        console.error('解析已选账单失败:', e)
      }
    }

    // 获取系统信息
    const sysInfo = uni.getSystemInfoSync()
    this.scrollHeight = sysInfo.windowHeight - 100

    this.loadData()
  }
}
</script>

<style lang="scss" scoped>
.bill-select-page {
  min-height: 100vh;
  background: #F5F6FA;
  padding-bottom: 140rpx;
}

.filter-tabs {
  white-space: nowrap;
  padding: 16rpx 32rpx;
  background: #FFFFFF;
}

.filter-tab {
  display: inline-block;
  padding: 16rpx 32rpx;
  margin-right: 16rpx;
  border-radius: 40rpx;
  font-size: 26rpx;
  color: #6B7280;
  background: #F3F4F6;
}

.filter-tab.active {
  background: #2563EB;
  color: #FFFFFF;
}

.bill-list {
  padding: 16rpx 32rpx;
}

.bill-card {
  background: #FFFFFF;
  border-radius: 16rpx;
  padding: 28rpx;
  margin-bottom: 16rpx;
  box-shadow: 0 2rpx 12rpx rgba(0, 0, 0, 0.04);
}

.bill-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16rpx;
}

.bill-info {
  flex: 1;
}

.bill-merchant {
  display: block;
  font-size: 28rpx;
  font-weight: 600;
  color: #1F2937;
}

.bill-no {
  display: block;
  font-size: 22rpx;
  color: #9CA3AF;
  margin-top: 4rpx;
}

.bill-check {
  width: 48rpx;
  height: 48rpx;
  border: 3rpx solid #D1D5DB;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
}

.bill-check.checked {
  background: #2563EB;
  border-color: #2563EB;
}

.check-icon {
  font-size: 32rpx;
  color: #FFFFFF;
}

.bill-body {
  border-top: 1rpx solid #F3F4F6;
  padding-top: 16rpx;
}

.bill-amount-row {
  display: flex;
  gap: 0;
}

.bill-amount-item {
  flex: 1;
  text-align: center;
}

.amount-label {
  display: block;
  font-size: 22rpx;
  color: #9CA3AF;
}

.amount-value {
  display: block;
  font-size: 26rpx;
  font-weight: 600;
  color: #1F2937;
  margin-top: 4rpx;
}

.amount-value.paid {
  color: #10B981;
}

.bill-date {
  text-align: center;
  font-size: 22rpx;
  color: #9CA3AF;
  margin-top: 12rpx;
}

.loading-tip,
.empty-tip {
  text-align: center;
  padding: 40rpx;
  font-size: 26rpx;
  color: #9CA3AF;
}

.bottom-bar {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  background: #FFFFFF;
  padding: 24rpx 32rpx;
  box-shadow: 0 -4rpx 16rpx rgba(0, 0, 0, 0.08);
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.selected-info {
  flex: 1;
}

.selected-count {
  display: block;
  font-size: 24rpx;
  color: #6B7280;
}

.selected-amount {
  display: block;
  font-size: 32rpx;
  font-weight: 700;
  color: #2563EB;
}

.confirm-btn {
  width: 200rpx;
  height: 72rpx;
  background: #2563EB;
  border-radius: 16rpx;
  color: #FFFFFF;
  font-size: 28rpx;
  font-weight: 600;
  border: none;
}

.confirm-btn[disabled] {
  background: #D1D5DB;
}
</style>
