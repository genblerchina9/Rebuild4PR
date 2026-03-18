<template>
  <view class="invoice-detail-page">
    <scroll-view scroll-y class="detail-scroll" :style="{ height: scrollHeight + 'px' }">
      <!-- 加载状态 -->
      <view v-if="loading" class="loading-wrap">
        <text class="loading-text">加载中...</text>
      </view>

      <!-- 详情内容 -->
      <view v-else-if="requestDetail">
        <!-- 状态卡片 -->
        <view class="status-card">
          <view class="status-icon" :class="'st-' + getStatusType(requestDetail.status)">
            <text>{{ getStatusIcon(requestDetail.status) }}</text>
          </view>
          <view class="status-info">
            <text class="status-label">{{ getStatusLabel(requestDetail.status) }}</text>
            <text class="status-time">{{ formatTime(requestDetail.createTime) }}</text>
          </view>
        </view>

        <!-- 申请信息 -->
        <view class="section">
          <view class="section-title">申请信息</view>
          <view class="info-list">
            <view class="info-item">
              <text class="info-label">申请编号</text>
              <text class="info-value">{{ requestDetail.requestNo }}</text>
            </view>
            <view class="info-item">
              <text class="info-label">开票金额</text>
              <text class="info-value amount">¥{{ formatMoney(requestDetail.totalAmount) }}</text>
            </view>
            <view class="info-item">
              <text class="info-label">抬头类型</text>
              <text class="info-value">{{ requestDetail.titleType === 1 ? '个人' : '单位' }}</text>
            </view>
            <view class="info-item">
              <text class="info-label">发票抬头</text>
              <text class="info-value">{{ requestDetail.buyerName || '-' }}</text>
            </view>
            <view class="info-item" v-if="requestDetail.buyerTaxNo">
              <text class="info-label">纳税人识别号</text>
              <text class="info-value">{{ requestDetail.buyerTaxNo }}</text>
            </view>
            <view class="info-item">
              <text class="info-label">交付方式</text>
              <text class="info-value">{{ getDeliverTypeLabel(requestDetail.deliverType) }}</text>
            </view>
            <view class="info-item" v-if="requestDetail.remark">
              <text class="info-label">备注</text>
              <text class="info-value">{{ requestDetail.remark }}</text>
            </view>
          </view>
        </view>

        <!-- 发票信息（已开票时显示） -->
        <view class="section" v-if="requestDetail.status === 'DONE' && requestDetail.invoiceRecord">
          <view class="section-title">发票信息</view>
          <view class="info-list">
            <view class="info-item">
              <text class="info-label">发票号码</text>
              <text class="info-value">{{ requestDetail.invoiceRecord.invoiceNo || '-' }}</text>
            </view>
            <view class="info-item">
              <text class="info-label">发票类型</text>
              <text class="info-value">{{ getInvoiceTypeLabel(requestDetail.invoiceRecord.invoiceType) }}</text>
            </view>
            <view class="info-item" v-if="requestDetail.invoiceRecord.invoiceDate">
              <text class="info-label">开票日期</text>
              <text class="info-value">{{ formatDate(requestDetail.invoiceRecord.invoiceDate) }}</text>
            </view>
            <view class="info-item" v-if="requestDetail.invoiceRecord.pdfUrl">
              <button class="download-btn" @tap="downloadPdf">
                <text>下载发票PDF</text>
              </button>
            </view>
          </view>
        </view>

        <!-- 关联账单 -->
        <view class="section" v-if="bills.length > 0">
          <view class="section-title">关联账单</view>
          <view class="bill-list">
            <view class="bill-item" v-for="bill in bills" :key="bill.id">
              <view class="bill-header">
                <text class="bill-no">{{ bill.billNo }}</text>
                <text class="bill-amount">¥{{ formatMoney(bill.paidAmount) }}</text>
              </view>
              <view class="bill-info">
                <text class="bill-contract">{{ bill.contractNo || '' }}</text>
                <text class="bill-period">第{{ bill.periodNum }}期</text>
              </view>
            </view>
          </view>
        </view>

        <!-- 错误提示 -->
        <view v-if="error" class="error-tip">
          <text class="error-icon">&#9888;</text>
          <text class="error-text">{{ error }}</text>
        </view>
      </view>
      </scroll-view>
  </view>
</template>

<script>
import { ref, reactive } from 'vue'
import { getInvoiceRequestDetail } from '../api/invoice'

export default {
  data() {
    return {
      loading: false,
      error: '',
      requestDetail: null,
      bills: [],
      scrollHeight: 500,
      requestId: null,
      statusMap: {
        PENDING: { label: '待开票', type: 'info', icon: '&#128336;' },
        PROCESSING: { label: '开票中', type: 'warning', icon: '&#128334;' },
        DONE: { label: '已完成', type: 'success', icon: '&#10004;' },
        FAILED: { label: '失败', type: 'danger', icon: '&#10006;' }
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

    formatDate(timeStr) {
      if (!timeStr) return '-'
      const date = new Date(timeStr)
      return date.getFullYear() + '-' +
        String(date.getMonth() + 1).padStart(2, '0') + '-' +
        String(date.getDate()).padStart(2, '0')
    },

    // 获取状态标签
    getStatusLabel(status) {
      return (this.statusMap[status] || {}).label || status
    },

    // 获取状态类型
    getStatusType(status) {
      return (this.statusMap[status] || {}).type || 'info'
    },

    // 获取状态图标
    getStatusIcon(status) {
      return (this.statusMap[status] || {}).icon || '&#128336;'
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

    // 加载详情
    async loadDetail() {
      this.loading = true
      this.error = ''

      try {
        const res = await getInvoiceRequestDetail(this.requestId)
        if (res.code === 200 && res.data) {
          this.requestDetail = res.data
          this.bills = res.data.items || []
        } else {
          this.error = res.message || '加载失败'
        }
      } catch (e) {
        console.error('加载详情失败:', e)
        this.error = '加载失败，请重试'
      } finally {
        this.loading = false
      }
    },

    // 下载PDF
    downloadPdf() {
      if (this.requestDetail?.invoiceRecord?.pdfUrl) {
        uni.downloadFile({
          url: this.requestDetail.invoiceRecord.pdfUrl,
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
    if (options.id) {
      this.requestId = options.id
    }

    // 获取系统信息
    const sysInfo = uni.getSystemInfoSync()
    this.scrollHeight = sysInfo.windowHeight

    this.loadDetail()
  }
}
</script>

<style lang="scss" scoped>
.invoice-detail-page {
  min-height: 100vh;
  background: #F5F6FA;
}

.detail-scroll {
  padding: 24rpx 32rpx;
  box-sizing: border-box;
}

.loading-wrap {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 200rpx 0;
}

.loading-text {
  font-size: 28rpx;
  color: #9CA3AF;
}

.status-card {
  background: #FFFFFF;
  border-radius: 24rpx;
  padding: 48rpx 32rpx;
  margin-bottom: 24rpx;
  display: flex;
  align-items: center;
  gap: 32rpx;
}

.status-icon {
  width: 120rpx;
  height: 120rpx;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 64rpx;
}

.status-icon.st-info { background: #F0F2F5; color: #6B7280; }
.status-icon.st-warning { background: #FFF8E6; color: #D49800; }
.status-icon.st-success { background: #E6FFF5; color: #10B981; }
.status-icon.st-danger { background: #FFE8EB; color: #EF4444; }

.status-info {
  flex: 1;
}

.status-label {
  display: block;
  font-size: 32rpx;
  font-weight: 600;
  color: #1F2937;
  margin-bottom: 8rpx;
}

.status-time {
  font-size: 24rpx;
  color: #9CA3AF;
}

.section {
  background: #FFFFFF;
  border-radius: 24rpx;
  padding: 32rpx;
  margin-bottom: 24rpx;
  overflow: hidden;
  box-sizing: border-box;
}

.section-title {
  font-size: 28rpx;
  font-weight: 600;
  color: #1F2937;
  margin-bottom: 24rpx;
  padding-bottom: 16rpx;
  border-bottom: 2rpx solid #F3F4F6;
}

.info-list {
  display: flex;
  flex-direction: column;
  gap: 24rpx;
}

.info-item {
  display: flex;
  flex-direction: column;
  gap: 8rpx;
}

.info-label {
  font-size: 24rpx;
  color: #9CA3AF;
}

.info-value {
  font-size: 28rpx;
  color: #1F2937;
  font-weight: 500;
  word-break: break-all;
}

.info-value.amount {
  font-size: 32rpx;
  font-weight: 700;
  color: #2563EB;
}

.download-btn {
  margin-top: 16rpx;
  padding: 20rpx 48rpx;
  background: #10B981;
  color: #FFFFFF;
  border: none;
  border-radius: 12rpx;
  font-size: 26rpx;
  font-weight: 600;
}

.bill-list {
  display: flex;
  flex-direction: column;
  gap: 16rpx;
}

.bill-item {
  background: #F9FAFB;
  border-radius: 12rpx;
  padding: 24rpx;
}

.bill-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12rpx;
}

.bill-no {
  font-size: 26rpx;
  font-weight: 600;
  color: #1F2937;
}

.bill-amount {
  font-size: 28rpx;
  font-weight: 700;
  color: #10B981;
}

.bill-info {
  display: flex;
  gap: 16rpx;
  font-size: 22rpx;
  color: #9CA3AF;
}

.error-tip {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 200rpx 0;
}

.error-icon {
  font-size: 120rpx;
  margin-bottom: 24rpx;
}

.error-text {
  font-size: 28rpx;
  color: #9CA3AF;
}
</style>
