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
        @tap="goDetail(item)"
      >
        <view class="request-header">
          <view class="request-info">
            <text class="request-no">{{ item.requestNo }}</text>
            <text class="request-time">{{ formatTime(item.createTime) }}</text>
          </view>
          <view class="request-status" :class="'st-' + getStatusType(item.status)">
            <text>{{ getStatusLabel(item.status) }}</text>
          </view>
        </view>

        <view class="request-body">
          <view class="request-amount">
            <text class="amount-label">开票金额</text>
            <text class="amount-value">¥{{ formatMoney(item.totalAmount) }}</text>
          </view>
          <view class="request-meta">
            <view class="meta-item" v-if="item.invoiceType">
              <text class="meta-label">发票类型</text>
              <text class="meta-value">{{ getInvoiceTypeLabel(item.invoiceType) }}</text>
            </view>
            <view class="meta-item">
              <text class="meta-label">交付方式</text>
              <text class="meta-value">{{ getDeliverTypeLabel(item.deliverType) }}</text>
            </view>
          </view>
        </view>

        <!-- 发票信息（已开票时显示） -->
        <view class="invoice-result" v-if="item.status === 'DONE' && item.invoiceRecord">
          <view class="result-row">
            <text class="result-label">发票号码</text>
            <text class="result-value">{{ item.invoiceRecord.invoiceNo || '-' }}</text>
          </view>
          <view class="result-row" v-if="item.invoiceRecord.pdfUrl">
            <button class="download-btn" @tap.stop="downloadPdf(item.invoiceRecord)">
              下载发票
            </button>
          </view>
        </view>
      </view>

      <!-- 加载状态 -->
      <view v-if="loading" class="loading-tip">
        <text>加载中...</text>
      </view>
      <view v-if="!loading && noMore && requestList.length > 0" class="loading-tip">
        <text>没有更多了</text>
      </view>
      <view v-if="!loading && requestList.length === 0" class="empty-tip">
        <text class="empty-icon">&#128196;</text>
        <text class="empty-text">暂无开票申请</text>
      </view>
    </scroll-view>
  </view>
</template>

<script>
import { ref, reactive } from 'vue'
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
        { key: 'ALL', label: '全部' },
        { key: 'PENDING', label: '待开票' },
        { key: 'PROCESSING', label: '开票中' },
          { key: 'DONE', label: '已完成' },
        { key: 'FAILED', label: '失败' }
      ],
      statusMap: {
        PENDING: { label: '待开票', type: 'info' },
        PROCESSING: { label: '开票中', type: 'warning' },
        DONE: { label: '已完成', type: 'success' },
        FAILED: { label: '失败', type: 'danger' }
      }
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

    // 格式化时间
    formatTime(timeStr) {
      if (!timeStr) return '-'
      const date = new Date(timeStr)
      const month = String(date.getMonth() + 1).padStart(2, '0')
      const day = String(date.getDate()).padStart(2, '0')
      const hour = String(date.getHours()).padStart(2, '0')
      const minute = String(date.getMinutes()).padStart(2, '0')
      return month + '-' + day + ' ' + hour + ':' + minute
    },

    // 获取状态标签
    getStatusLabel(status) {
      return (this.statusMap[status] || {}).label || status
    },

    // 获取状态类型
    getStatusType(status) {
      return (this.statusMap[status] || {}).type || 'info'
    },

    // 获取发票类型标签
    getInvoiceTypeLabel(type) {
      if (type === '1') return '专用发票'
      if (type === '2') return '普通发票'
      return '-'
    },

    // 获取交付方式标签
    getDeliverTypeLabel(type) {
      if (type === '1') return '微信卡包'
      if (type === '2') return '邮箱'
      return '-'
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
        const res = await getMyInvoiceRequests(this.queryParams)
        const data = res.data

        if (data && data.records) {
          this.requestList = data.records
          this.noMore = data.records.length < this.queryParams.size
        } else {
          this.requestList = []
          this.noMore = true
        }
      } catch (e) {
        console.error('加载申请列表失败:', e)
        this.requestList = []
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
        const res = await getMyInvoiceRequests(this.queryParams)
        const data = res.data

        if (data && data.records) {
          this.requestList = this.requestList.concat(data.records)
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

    // 下拉刷新
    async onRefresh() {
      this.refreshing = true
      this.queryParams.page = 1
      await this.loadData()
      this.refreshing = false
    },

    // 查看详情
    goDetail(item) {
      uni.navigateTo({
        url: '/pagesBusiness/invoice/detail?id=' + item.id
      })
    },

    // 下载PDF
    downloadPdf(invoiceRecord) {
      if (invoiceRecord.pdfUrl) {
        // 小程序中下载PDF需要使用uni.downloadFile或打开新页面
        uni.downloadFile({
          url: invoiceRecord.pdfUrl,
          success: (res) => {
            if (res.statusCode === 200) {
              uni.openDocument({
                filePath: res.tempFilePath,
                showMenu: true
              })
            }
          }
        })
      }
    }
  },
  onLoad(options) {
    // 获取系统信息
    const sysInfo = uni.getSystemInfoSync()
    this.scrollHeight = sysInfo.windowHeight - 100

    // 如果传入了状态，则筛选该状态
    if (options.status) {
      this.activeStatus = options.status
      this.queryParams.status = options.status
    }

    this.loadData()
  }
}
</script>

<style lang="scss" scoped>
.my-requests-page {
  min-height: 100vh;
  background: #F5F6FA;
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

.request-list {
  padding: 16rpx 32rpx;
}

.request-card {
  background: #FFFFFF;
  border-radius: 16rpx;
  padding: 28rpx;
  margin-bottom: 16rpx;
  box-shadow: 0 2rpx 12rpx rgba(0, 0, 0, 0.04);
}

.request-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16rpx;
}

.request-info {
  flex: 1;
}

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
  margin-top: 4rpx;
}

.request-status {
  padding: 8rpx 20rpx;
  border-radius: 8rpx;
  font-size: 22rpx;
  font-weight: 600;
  flex-shrink: 0;
}

.st-warning { background: #FFF8E6; color: #D49800; }
.st-primary { background: #E8EEFF; color: #2563EB; }
.st-success { background: #E6FFF5; color: #10B981; }
.st-danger { background: #FFE8EB; color: #EF4444; }
.st-info { background: #F0F2F5; color: #6B7280; }

.request-body {
  border-top: 1rpx solid #F3F4F6;
  padding-top: 16rpx;
}

.request-amount {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12rpx;
}

.amount-label {
  font-size: 24rpx;
  color: #6B7280;
}

.amount-value {
  font-size: 32rpx;
  font-weight: 700;
  color: #2563EB;
}

.request-meta {
  display: flex;
  gap: 32rpx;
}

.meta-item {
  display: flex;
  flex-direction: column;
  gap: 4rpx;
}

.meta-label {
  font-size: 22rpx;
  color: #9CA3AF;
}

.meta-value {
  font-size: 24rpx;
  color: #1F2937;
}

.invoice-result {
  margin-top: 16rpx;
  padding-top: 16rpx;
  border-top: 1rpx dashed #E5E7EB;
}

.result-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12rpx;
}

.result-row:last-child {
  margin-bottom: 0;
}

.result-label {
  font-size: 24rpx;
  color: #6B7280;
}

.result-value {
  font-size: 24rpx;
  color: #1F2937;
  font-weight: 500;
}

.download-btn {
  padding: 12rpx 32rpx;
  background: #10B981;
  color: #FFFFFF;
  border: none;
  border-radius: 8rpx;
  font-size: 24rpx;
}

.loading-tip,
.empty-tip {
  text-align: center;
  padding: 40rpx;
  font-size: 26rpx;
  color: #9CA3AF;
}

.empty-icon {
  font-size: 120rpx;
  display: block;
  margin-bottom: 16rpx;
}

.empty-text {
  font-size: 28rpx;
  color: #9CA3AF;
}
</style>
