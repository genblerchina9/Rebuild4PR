<template>
  <view class="invoice-detail-page">
    <!-- 加载状态 -->
    <view v-if="loading" class="loading-wrap">
      <view class="loading-spinner"></view>
      <text class="loading-text">加载中...</text>
    </view>

    <!-- 详情内容 -->
    <scroll-view v-else-if="requestDetail" scroll-y class="detail-scroll" :style="{ height: scrollHeight + 'px' }">
      <!-- 状态卡片 -->
      <view class="status-card" :class="'status-' + (requestDetail.status || 'PENDING').toLowerCase()">
        <view class="status-icon">
          <AppIcon :name="getStatusIcon(requestDetail.status)" color="#FFFFFF" :size="44" />
        </view>
        <view class="status-info">
          <text class="status-label">{{ getStatusLabel(requestDetail.status) }}</text>
          <text class="status-time">{{ formatTime(requestDetail.createTime) }}</text>
        </view>
      </view>

      <!-- 申请信息 -->
      <view class="section">
        <view class="section-header">
          <text class="section-title">申请信息</text>
        </view>
        <view class="section-body">
          <view class="info-row">
            <text class="info-label">申请编号</text>
            <text class="info-value">{{ requestDetail.requestNo || '-' }}</text>
          </view>
          <view class="info-row">
            <text class="info-label">开票金额</text>
            <text class="info-value amount">¥{{ formatMoney(requestDetail.totalAmount) }}</text>
          </view>
          <view class="info-row">
            <text class="info-label">抬头类型</text>
            <text class="info-value">{{ requestDetail.titleType === 1 ? '个人' : '单位' }}</text>
          </view>
          <view class="info-row">
            <text class="info-label">发票抬头</text>
            <text class="info-value">{{ requestDetail.buyerName || '-' }}</text>
          </view>
          <view class="info-row" v-if="requestDetail.buyerTaxNo">
            <text class="info-label">纳税人识别号</text>
            <text class="info-value">{{ requestDetail.buyerTaxNo }}</text>
          </view>
          <view class="info-row">
            <text class="info-label">交付方式</text>
            <text class="info-value">{{ getDeliverTypeLabel(requestDetail.deliverType) }}</text>
          </view>
          <view class="info-row" v-if="requestDetail.buyerEmail">
            <text class="info-label">接收邮箱</text>
            <text class="info-value">{{ requestDetail.buyerEmail }}</text>
          </view>
          <view class="info-row" v-if="requestDetail.remark">
            <text class="info-label">备注</text>
            <text class="info-value">{{ requestDetail.remark }}</text>
          </view>
        </view>
      </view>

      <!-- 发票信息（已开票时显示） -->
      <view class="section" v-if="invoiceRecord">
        <view class="section-header">
          <text class="section-title">发票信息</text>
        </view>
        <view class="section-body">
          <view class="invoice-card">
            <view class="invoice-no">发票号码：{{ invoiceRecord.invoiceNo || '-' }}</view>
            <view class="invoice-meta">
              <text>{{ getInvoiceTypeLabel(invoiceRecord.invoiceType) }}</text>
              <text>{{ formatDate(invoiceRecord.invoiceDate) }}</text>
            </view>
          </view>
          <view class="download-group">
            <button class="download-btn primary" @tap="downloadPdf" :disabled="!invoiceRecord.pdfUrl">
              <text class="btn-icon">PDF</text>
              <text>下载PDF</text>
            </button>
            <button class="download-btn secondary" @tap="downloadOfd" :disabled="!invoiceRecord.ofdUrl">
              <text class="btn-icon">OFD</text>
              <text>下载OFD</text>
            </button>
          </view>
          <view class="download-tip" v-if="!invoiceRecord.pdfUrl && !invoiceRecord.ofdUrl">
            <text>发票文件暂未生成，请稍后再试</text>
          </view>
        </view>
      </view>

      <!-- 关联账单 -->
      <view class="section" v-if="bills.length > 0">
        <view class="section-header">
          <text class="section-title">关联账单（{{ bills.length }}笔）</text>
        </view>
        <view class="section-body">
          <view class="bill-item" v-for="bill in bills" :key="bill.id">
            <view class="bill-header">
              <text class="bill-no">{{ bill.billNo || '-' }}</text>
              <text class="bill-amount">¥{{ formatMoney(bill.amount) }}</text>
            </view>
            <view class="bill-meta">
              <text>{{ bill.contractNo || '' }}</text>
              <text v-if="bill.periodNum">第{{ bill.periodNum }}期</text>
            </view>
          </view>
        </view>
      </view>

      <!-- 底部留白 -->
      <view style="height: 32rpx;"></view>
    </scroll-view>

    <!-- 错误状态 -->
    <view v-else class="error-wrap">
      <AppIcon name="emptyData" color="#C7C7CC" :size="80" />
      <text class="error-text">{{ error || '加载失败' }}</text>
      <button class="retry-btn" @tap="loadDetail">重新加载</button>
    </view>
  </view>
</template>

<script>
import { getInvoiceRequestDetail } from '../api/invoice'

export default {
  data() {
    return {
      loading: false,
      error: '',
      requestDetail: null,
      invoiceRecord: null,
      bills: [],
      scrollHeight: 500,
      requestId: null,
      statusMap: {
        PENDING: { label: '待开票', type: 'pending', icon: 'hourglass' },
        PROCESSING: { label: '开票中', type: 'processing', icon: 'clock' },
        DONE: { label: '已开票', type: 'done', icon: 'check' },
        FAILED: { label: '开票失败', type: 'failed', icon: 'close' }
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
      var date = new Date(timeStr)
      var month = String(date.getMonth() + 1).padStart(2, '0')
      var day = String(date.getDate()).padStart(2, '0')
      var hour = String(date.getHours()).padStart(2, '0')
      var minute = String(date.getMinutes()).padStart(2, '0')
      return month + '-' + day + ' ' + hour + ':' + minute
    },

    formatDate(timeStr) {
      if (!timeStr) return '-'
      var date = new Date(timeStr)
      return date.getFullYear() + '-' +
        String(date.getMonth() + 1).padStart(2, '0') + '-' +
        String(date.getDate()).padStart(2, '0')
    },

    getStatusLabel(status) {
      return (this.statusMap[status] || {}).label || status
    },

    getStatusIcon(status) {
      return (this.statusMap[status] || {}).icon || 'hourglass'
    },

    getInvoiceTypeLabel(type) {
      if (type === '1') return '专票'
      if (type === '2') return '普票'
      return '-'
    },

    getDeliverTypeLabel(type) {
      if (type === '1') return '微信卡包'
      if (type === '2') return '邮箱'
      return '-'
    },

    async loadDetail() {
      if (!this.requestId) return
      this.loading = true
      this.error = ''

      try {
        var res = await getInvoiceRequestDetail(this.requestId)
        if (res.code === 200 && res.data) {
          // 后端返回 { request: {...}, invoiceInfo: {...} }
          this.requestDetail = res.data.request || res.data
          this.invoiceRecord = this.requestDetail.invoiceRecord || null
          this.bills = this.requestDetail.items || []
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

    downloadFile(url, fileType) {
      if (!url) {
        uni.showToast({ title: '文件地址不存在', icon: 'none' })
        return
      }

      uni.showLoading({ title: '下载中...' })

      uni.downloadFile({
        url: url,
        success: function(res) {
          uni.hideLoading()
          if (res.statusCode === 200) {
            uni.openDocument({
              filePath: res.tempFilePath,
              fileType: fileType,
              showMenu: true,
              success: function() {
                // 打开成功
              },
              fail: function(err) {
                console.error('打开文档失败:', err)
                uni.showToast({ title: '打开文件失败', icon: 'none' })
              }
            })
          } else {
            uni.showToast({ title: '下载失败', icon: 'none' })
          }
        },
        fail: function(err) {
          uni.hideLoading()
          console.error('下载失败:', err)
          uni.showToast({ title: '下载失败', icon: 'none' })
        }
      })
    },

    downloadPdf() {
      if (this.invoiceRecord && this.invoiceRecord.pdfUrl) {
        this.downloadFile(this.invoiceRecord.pdfUrl, 'pdf')
      } else {
        uni.showToast({ title: 'PDF文件暂未生成', icon: 'none' })
      }
    },

    downloadOfd() {
      if (this.invoiceRecord && this.invoiceRecord.ofdUrl) {
        this.downloadFile(this.invoiceRecord.ofdUrl, 'ofd')
      } else {
        uni.showToast({ title: 'OFD文件暂未生成', icon: 'none' })
      }
    }
  },
  onLoad(options) {
    if (options.id) {
      this.requestId = options.id
    }
    var sysInfo = uni.getSystemInfoSync()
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

.loading-wrap {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 200rpx 0;
}

.loading-spinner {
  width: 64rpx;
  height: 64rpx;
  border: 4rpx solid #E5E7EB;
  border-top-color: #2563EB;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.loading-text {
  font-size: 28rpx;
  color: #9CA3AF;
  margin-top: 24rpx;
}

.detail-scroll {
  padding: 24rpx 32rpx;
  box-sizing: border-box;
}

// 状态卡片
.status-card {
  border-radius: 24rpx;
  padding: 40rpx 32rpx;
  margin-bottom: 24rpx;
  display: flex;
  align-items: center;
  gap: 24rpx;
  color: #fff;
}

.status-card.status-pending {
  background: linear-gradient(135deg, #F59E0B 0%, #D97706 100%);
}

.status-card.status-processing {
  background: linear-gradient(135deg, #3B82F6 0%, #2563EB 100%);
}

.status-card.status-done {
  background: linear-gradient(135deg, #10B981 0%, #059669 100%);
}

.status-card.status-failed {
  background: linear-gradient(135deg, #EF4444 0%, #DC2626 100%);
}

.status-icon {
  width: 100rpx;
  height: 100rpx;
  background: rgba(255,255,255,0.2);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 48rpx;
}

.status-info { flex: 1; }

.status-label {
  display: block;
  font-size: 36rpx;
  font-weight: 700;
  margin-bottom: 8rpx;
}

.status-time {
  font-size: 26rpx;
  opacity: 0.85;
}

// 区块
.section {
  background: #fff;
  border-radius: 24rpx;
  margin-bottom: 24rpx;
  overflow: hidden;
}

.section-header {
  padding: 28rpx 32rpx;
  border-bottom: 2rpx solid #F3F4F6;
}

.section-title {
  font-size: 30rpx;
  font-weight: 600;
  color: #111827;
}

.section-body {
  padding: 16rpx 32rpx 28rpx;
}

// 信息行
.info-row {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  padding: 20rpx 0;
  border-bottom: 2rpx solid #F9FAFB;
}

.info-row:last-child {
  border-bottom: none;
}

.info-label {
  font-size: 28rpx;
  color: #9CA3AF;
  flex-shrink: 0;
}

.info-value {
  font-size: 28rpx;
  color: #111827;
  text-align: right;
  flex: 1;
  margin-left: 24rpx;
  word-break: break-all;
}

.info-value.amount {
  font-size: 36rpx;
  font-weight: 700;
  color: #2563EB;
}

// 发票卡片
.invoice-card {
  background: #F0FDF4;
  border: 2rpx solid #BBF7D0;
  border-radius: 16rpx;
  padding: 24rpx;
  margin-bottom: 24rpx;
}

.invoice-no {
  font-size: 30rpx;
  font-weight: 700;
  color: #111827;
  margin-bottom: 12rpx;
}

.invoice-meta {
  display: flex;
  gap: 24rpx;
  font-size: 26rpx;
  color: #6B7280;
}

// 下载按钮组
.download-group {
  display: flex;
  gap: 20rpx;
}

.download-btn {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12rpx;
  padding: 24rpx 0;
  border-radius: 16rpx;
  border: none;
  font-size: 28rpx;
  font-weight: 600;
}

.download-btn.primary {
  background: #2563EB;
  color: #fff;
}

.download-btn.secondary {
  background: #10B981;
  color: #fff;
}

.download-btn[disabled] {
  opacity: 0.5;
}

.btn-icon {
  font-size: 24rpx;
  padding: 4rpx 12rpx;
  background: rgba(255,255,255,0.2);
  border-radius: 8rpx;
}

.download-tip {
  text-align: center;
  padding: 20rpx 0;
  font-size: 26rpx;
  color: #9CA3AF;
}

// 账单项
.bill-item {
  background: #F9FAFB;
  border-radius: 16rpx;
  padding: 24rpx;
  margin-bottom: 16rpx;
}

.bill-item:last-child {
  margin-bottom: 0;
}

.bill-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8rpx;
}

.bill-no {
  font-size: 28rpx;
  font-weight: 600;
  color: #111827;
}

.bill-amount {
  font-size: 30rpx;
  font-weight: 700;
  color: #10B981;
}

.bill-meta {
  display: flex;
  gap: 16rpx;
  font-size: 24rpx;
  color: #9CA3AF;
}

// 错误状态
.error-wrap {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 200rpx 48rpx;
}

.error-icon {
  font-size: 100rpx;
  margin-bottom: 24rpx;
}

.error-text {
  font-size: 28rpx;
  color: #9CA3AF;
  margin-bottom: 32rpx;
}

.retry-btn {
  padding: 20rpx 48rpx;
  background: #2563EB;
  color: #fff;
  border: none;
  border-radius: 12rpx;
  font-size: 28rpx;
}
</style>
