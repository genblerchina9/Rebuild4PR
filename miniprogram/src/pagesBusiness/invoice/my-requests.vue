<template>
  <view class="my-requests-page">
    <!-- 状态筛选 -->
    <scroll-view scroll-x class="filter-tabs">
      <view
        v-for="tab in statusTabs"
        :key="tab.key"
        class="filter-tab"
        :class="{ active: activeStatus === tab.key }"
        @tap="switchStatus(tab.key)"
      >
        <text>{{ tab.label }}</text>
        <view v-if="tab.count > 0" class="tab-badge">{{ tab.count }}</view>
      </view>
    </scroll-view>

    <!-- 申请列表 -->
    <scroll-view
      scroll-y
      class="request-list"
      :style="{ height: scrollHeight + 'px' }"
      refresher-enabled
      :refresher-triggered="refreshing"
      @refresherrefresh="onRefresh"
      @scrolltolower="loadMore"
    >
      <!-- 申请卡片 -->
      <view
        v-for="item in requestList"
        :key="item.id"
        class="request-card"
      >
        <!-- 顶部：单号+状态 -->
        <view class="card-header">
          <view class="header-left">
            <text class="request-no">{{ item.requestNo }}</text>
            <text class="request-time">{{ formatTime(item.createTime) }}</text>
          </view>
          <view class="status-badge" :class="'status-' + (item.status || 'PENDING').toLowerCase()">
            <view class="status-dot"></view>
            <text>{{ getStatusLabel(item.status) }}</text>
          </view>
        </view>

        <!-- 金额区域 -->
        <view class="card-amount">
          <text class="amount-label">开票金额</text>
          <text class="amount-val">¥{{ formatMoney(item.totalAmount) }}</text>
        </view>

        <!-- 信息区域 -->
        <view class="info-card">
          <view class="info-row">
            <text class="info-key">购买方</text>
            <text class="info-val">{{ item.buyerName || '-' }}</text>
          </view>
          <view class="info-row">
            <text class="info-key">交付方式</text>
            <text class="info-val">{{ getDeliverTypeLabel(item.deliverType) }}</text>
          </view>
          <view class="info-row" v-if="item.buyerEmail">
            <text class="info-key">邮箱</text>
            <text class="info-val">{{ item.buyerEmail }}</text>
          </view>
        </view>

        <!-- 底部：操作按钮 -->
        <view class="card-footer">
          <view class="bill-count">
            <text>{{ item.billCount || 1 }}笔账单</text>
          </view>
          <view class="action-buttons">
            <!-- 查看详情按钮 -->
            <view class="action-btn btn-detail" @tap="goDetail(item)">
              <text class="btn-icon">&#128065;</text>
              <text>查看详情</text>
            </view>
            <!-- 已完成：下载发票 -->
            <view
              v-if="item.status === 'DONE'"
              class="action-btn btn-primary"
              @tap="downloadPdf(item)"
            >
              <text class="btn-icon">&#128229;</text>
              <text>下载发票</text>
            </view>
            <!-- 失败：重新开票 -->
            <view
              v-if="item.status === 'FAILED'"
              class="action-btn btn-warning"
              @tap="retryInvoice(item)"
            >
              <text class="btn-icon">&#8635;</text>
              <text>重新开票</text>
            </view>
          </view>
        </view>
      </view>

      <!-- 加载状态 -->
      <view v-if="loading" class="loading-tip">
        <view class="loading-spinner"></view>
        <text>加载中...</text>
      </view>
      <view v-if="!loading && noMore && requestList.length > 0" class="loading-tip">
        <text>— 没有更多了 —</text>
      </view>
      <view v-if="!loading && requestList.length === 0" class="empty-state">
        <view class="empty-icon-wrap">
          <text class="empty-icon">&#128196;</text>
        </view>
        <text class="empty-title">暂无开票记录</text>
        <text class="empty-desc">您还没有申请过开票</text>
        <view class="empty-btn" @tap="goApply">
          <text>去申请开票</text>
        </view>
      </view>
    </scroll-view>
  </view>
</template>

<script>
import { getMyInvoiceRequests } from '../api/invoice'

export default {
  data() {
    return {
      activeStatus: 'ALL',
      loading: false,
      refreshing: false,
      noMore: false,
      requestList: [],
      scrollHeight: 500,
      queryParams: {
        page: 1,
        size: 20,
        status: 'ALL'
      },
      statusTabs: [
        { key: 'ALL', label: '全部', count: 0 },
        { key: 'PENDING', label: '待开票', count: 0 },
        { key: 'PROCESSING', label: '开票中', count: 0 },
        { key: 'DONE', label: '已完成', count: 0 },
        { key: 'FAILED', label: '失败', count: 0 }
      ],
      statusMap: {
        PENDING: { label: '待开票', type: 'pending' },
        PROCESSING: { label: '开票中', type: 'processing' },
        DONE: { label: '已完成', type: 'done' },
        FAILED: { label: '开票失败', type: 'failed' }
      }
    }
  },
  methods: {
    formatMoney(amount) {
      if (!amount && amount !== 0) return '0.00'
      return Number(amount).toLocaleString('zh-CN', {
        minimumFractionDigits: 2,
        maximumFractionDigits: 2
      })
    },

    formatTime(timeStr) {
      if (!timeStr) return '-'
      const date = new Date(timeStr)
      const month = String(date.getMonth() + 1).padStart(2, '0')
      const day = String(date.getDate()).padStart(2, '0')
      const hour = String(date.getHours()).padStart(2, '0')
      const minute = String(date.getMinutes()).padStart(2, '0')
      return month + '-' + day + ' ' + hour + ':' + minute
    },

    getStatusLabel(status) {
      return (this.statusMap[status] || {}).label || status || '未知'
    },

    getDeliverTypeLabel(type) {
      return type === '1' ? '微信卡包' : '邮箱发送'
    },

    switchStatus(key) {
      this.activeStatus = key
      this.queryParams.status = key
      this.queryParams.page = 1
      this.requestList = []
      this.noMore = false
      this.loadData()
    },

    async loadData() {
      this.loading = true
      try {
        const res = await getMyInvoiceRequests(this.queryParams)
        const data = res.data
        if (data && data.records) {
          this.requestList = this.queryParams.page === 1
            ? data.records
            : this.requestList.concat(data.records)
          this.noMore = data.records.length < this.queryParams.size
        } else {
          this.requestList = this.queryParams.page === 1 ? [] : this.requestList
          this.noMore = true
        }
      } catch (e) {
        console.error('加载列表失败:', e)
        uni.showToast({ title: '加载失败', icon: 'none' })
      } finally {
        this.loading = false
        this.refreshing = false
      }
    },

    async onRefresh() {
      this.refreshing = true
      this.queryParams.page = 1
      await this.loadData()
    },

    async loadMore() {
      if (this.loading || this.noMore) return
      this.queryParams.page++
      await this.loadData()
    },

    goDetail(item) {
      uni.navigateTo({
        url: '/pagesBusiness/invoice/detail?id=' + item.id
      })
    },

    goApply() {
      uni.navigateTo({
        url: '/pagesBusiness/invoice/request'
      })
    },

    downloadPdf(item) {
      uni.showToast({ title: '正在下载...', icon: 'loading' })
      // 实际下载逻辑
      if (item.invoiceRecord && item.invoiceRecord.pdfUrl) {
        uni.downloadFile({
          url: item.invoiceRecord.pdfUrl,
          success: (res) => {
            uni.openDocument({
              filePath: res.tempFilePath,
              fileType: 'pdf',
              success: () => {
                uni.hideToast()
              },
              fail: () => {
                uni.showToast({ title: '打开失败', icon: 'none' })
              }
            })
          },
          fail: () => {
            uni.showToast({ title: '下载失败', icon: 'none' })
          }
        })
      } else {
        uni.showToast({ title: '暂无发票文件', icon: 'none' })
      }
    },

    retryInvoice(item) {
      uni.showToast({ title: '请联系财务重新开票', icon: 'none' })
    }
  },
  onLoad() {
    const sysInfo = uni.getSystemInfoSync()
    this.scrollHeight = sysInfo.windowHeight - 50
    this.loadData()
  },
  onPullDownRefresh() {
    this.onRefresh()
  }
}
</script>

<style lang="scss" scoped>
.my-requests-page {
  min-height: 100vh;
  background: #F5F7FA;
}

.filter-tabs {
  white-space: nowrap;
  padding: 24rpx;
  background: #FFFFFF;
  box-shadow: 0 2rpx 12rpx rgba(0, 0, 0, 0.04);
}

.filter-tab {
  display: inline-flex;
  align-items: center;
  padding: 16rpx 32rpx;
  margin-right: 16rpx;
  border-radius: 40rpx;
  font-size: 26rpx;
  color: #6B7280;
  background: #F3F4F6;
  position: relative;

  .tab-badge {
    position: absolute;
    top: -8rpx;
    right: -8rpx;
    min-width: 32rpx;
    height: 32rpx;
    background: #EF4444;
    color: #FFFFFF;
    font-size: 20rpx;
    border-radius: 16rpx;
    display: flex;
    align-items: center;
    justify-content: center;
    padding: 0 8rpx;
  }
}

.filter-tab.active {
  background: linear-gradient(135deg, #2563EB, #3B82F6);
  color: #FFFFFF;
  font-weight: 600;
}

.request-list {
  padding: 16rpx 32rpx;
  box-sizing: border-box;
}

.request-card {
  background: #FFFFFF;
  border-radius: $radius-md;
  margin: 16rpx 32rpx;
  overflow: hidden;
  box-shadow: $shadow-card;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 28rpx 32rpx;
  border-bottom: 1rpx solid #F3F4F6;
}

.header-left {
  .request-no {
    display: block;
    font-size: 28rpx;
    font-weight: 600;
    color: #1F2937;
  }
  .request-time {
    display: block;
    font-size: 22rpx;
    color: #9CA3AF;
    margin-top: 6rpx;
  }
}

.status-badge {
  display: flex;
  align-items: center;
  padding: 10rpx 20rpx;
  border-radius: 24rpx;
  font-size: 22rpx;
  font-weight: 500;

  .status-dot {
    width: 12rpx;
    height: 12rpx;
    border-radius: 50%;
    margin-right: 10rpx;
  }

  &.status-pending {
    background: #FEF3C7;
    color: #D97706;
    .status-dot { background: #D97706; }
  }
  &.status-processing {
    background: #DBEAFE;
    color: #2563EB;
    .status-dot { background: #2563EB; animation: pulse 1.5s infinite; }
  }
  &.status-done {
    background: #D1FAE5;
    color: #059669;
    .status-dot { background: #059669; }
  }
  &.status-failed {
    background: #FEE2E2;
    color: #DC2626;
    .status-dot { background: #DC2626; }
  }
}

@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.5; }
}

.card-amount {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 28rpx 32rpx;
  border-bottom: 2rpx solid $bg-page;

  .amount-label {
    font-size: 26rpx;
    color: $text-secondary;
  }
  .amount-val {
    font-size: 40rpx;
    font-weight: 700;
    color: $text-primary;
  }
}

.info-card {
  background: $bg-card;
  margin: 0;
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

.card-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20rpx 32rpx;
  background: #F9FAFB;
  border-top: 1rpx solid #F3F4F6;
}

.bill-count {
  font-size: 24rpx;
  color: #9CA3AF;
}

.action-buttons {
  display: flex;
  gap: 16rpx;
}

.action-btn {
  display: flex;
  align-items: center;
  padding: 14rpx 28rpx;
  border-radius: 12rpx;
  font-size: 24rpx;
  font-weight: 500;

  .btn-icon {
    font-size: 28rpx;
    margin-right: 8rpx;
  }

  &.btn-detail {
    background: #F3F4F6;
    color: #4B5563;
  }
  &.btn-primary {
    background: linear-gradient(135deg, #2563EB, #3B82F6);
    color: #FFFFFF;
  }
  &.btn-warning {
    background: linear-gradient(135deg, #F59E0B, #FBBF24);
    color: #FFFFFF;
  }
}

.loading-tip {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40rpx;
  font-size: 26rpx;
  color: #9CA3AF;
}

.loading-spinner {
  width: 32rpx;
  height: 32rpx;
  border: 4rpx solid #E5E7EB;
  border-top-color: #2563EB;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
  margin-right: 16rpx;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 100rpx 40rpx;
}

.empty-icon-wrap {
  width: 160rpx;
  height: 160rpx;
  background: linear-gradient(135deg, #EFF6FF, #DBEAFE);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 32rpx;

  .empty-icon {
    font-size: 72rpx;
    color: #2563EB;
  }
}

.empty-title {
  font-size: 32rpx;
  font-weight: 600;
  color: #1F2937;
  margin-bottom: 12rpx;
}

.empty-desc {
  font-size: 26rpx;
  color: #9CA3AF;
  margin-bottom: 40rpx;
}

.empty-btn {
  padding: 20rpx 60rpx;
  background: linear-gradient(135deg, #2563EB, #3B82F6);
  border-radius: 40rpx;
  color: #FFFFFF;
  font-size: 28rpx;
  font-weight: 600;
}
</style>
