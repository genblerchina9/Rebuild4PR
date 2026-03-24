<template>
  <view class="invoice-request-page">
    <scroll-view
      scroll-y
      class="page-scroll"
      :style="{ height: scrollHeight + 'px' }"
    >
      <!-- 顶部栏：添加账单(左) + 开票记录(右) -->
      <view class="top-bar">
        <view class="top-left-btn" @tap="goSelectBills">
          <text class="btn-icon">+</text>
          <text class="btn-text">添加账单</text>
        </view>
        <view class="top-right-btn" @tap="goToMyRequests">
          <text class="btn-text">开票记录</text>
        </view>
      </view>

      <!-- 已选账单汇总 -->
      <view class="summary-section">
        <view class="summary-card">
          <text class="summary-label">已选账单</text>
          <view class="summary-amount-wrap">
            <text class="summary-amount">¥{{ formatMoney(totalAmount) }}</text>
            <text class="summary-count">{{ selectedBills.length }}笔</text>
          </view>
        </view>
      </view>

      <!-- 已选账单列表 -->
      <view class="selected-bills" v-if="selectedBills.length > 0">
        <scroll-view scroll-x class="bills-scroll">
          <view class="bill-tag" v-for="(bill, index) in selectedBills" :key="bill.id">
            <text class="bill-no">{{ bill.billNo }}</text>
            <text class="bill-amount">¥{{ formatMoney(bill.paidAmount || bill.planAmount) }}</text>
            <text class="bill-remove" @tap="removeBill(index)">&#10005;</text>
          </view>
        </scroll-view>
      </view>

      <!-- 开票信息选择 -->
      <view class="invoice-info-section">
        <view class="section-header">
          <text class="section-title">发票抬头</text>
          <text class="section-action" @tap="goSelectInvoiceInfo">
            {{ selectedInvoiceInfo ? '更换' : '选择' }} >
          </text>
        </view>

        <view class="info-card" v-if="selectedInvoiceInfo">
          <view class="info-row">
            <text class="info-label">抬头类型</text>
            <text class="info-value">
              <text class="type-tag" :class="selectedInvoiceInfo.titleType === 1 ? 'company' : 'personal'">
                {{ selectedInvoiceInfo.titleType === 1 ? '企业' : '个人' }}
              </text>
            </text>
          </view>
          <view class="info-row">
            <text class="info-label">发票抬头</text>
            <text class="info-value">{{ selectedInvoiceInfo.titleName }}</text>
          </view>
          <view class="info-row" v-if="selectedInvoiceInfo.taxNo">
            <text class="info-label">税号</text>
            <text class="info-value">{{ selectedInvoiceInfo.taxNo }}</text>
          </view>
          <view class="info-row" v-if="selectedInvoiceInfo.phone">
            <text class="info-label">电话</text>
            <text class="info-value">{{ selectedInvoiceInfo.phone }}</text>
          </view>
          <view class="info-row" v-if="selectedInvoiceInfo.email">
            <text class="info-label">邮箱</text>
            <text class="info-value">{{ selectedInvoiceInfo.email }}</text>
          </view>
        </view>

        <view class="empty-info" v-else @tap="goSelectInvoiceInfo">
          <text class="empty-text">请选择开票信息</text>
          <text class="empty-action">+ 新增开票信息</text>
        </view>
      </view>

      <!-- 交付方式 -->
      <view class="deliver-section">
        <view class="section-title">交付方式</view>
        <view class="deliver-options">
          <view
            class="deliver-option"
            :class="{ active: formData.deliverType === '1' }"
            @tap="formData.deliverType = '1'"
          >
            <view class="option-icon">&#128178;</view>
            <text class="option-text">微信卡包</text>
          </view>
          <view
            class="deliver-option"
            :class="{ active: formData.deliverType === '2' }"
            @tap="formData.deliverType = '2'"
          >
            <view class="option-icon">&#128233;</view>
            <text class="option-text">邮箱</text>
          </view>
        </view>
        <view class="email-input-wrap" v-if="formData.deliverType === '2'">
          <text class="email-label">接收邮箱地址</text>
          <input
            class="email-input"
            type="text"
            :placeholder="getEmailPlaceholder()"
            v-model="formData.buyerEmail"
          />
        </view>
      </view>

      <!-- 备注 -->
      <view class="remark-section">
        <view class="section-title">备注</view>
        <textarea
          class="remark-input"
          placeholder="请输入备注信息（选填）"
          v-model="formData.remark"
          maxlength="200"
        />
      </view>

      <!-- 底部留白 -->
      <view style="height: 200rpx;"></view>
    </scroll-view>

    <!-- 提交按钮 -->
    <view class="submit-section">
      <button class="submit-btn" :disabled="submitting || selectedBills.length === 0" @tap="handleSubmit">
        <text v-if="!submitting">提交申请</text>
        <text v-else>提交中...</text>
      </button>
    </view>
  </view>
</template>

<script>
import { createInvoiceRequest, getDefaultInvoiceInfo } from '../api/invoice'

export default {
  data() {
    return {
      selectedBills: [],
      selectedInvoiceInfo: null,
      formData: {
        deliverType: '2',
        buyerEmail: '',
        remark: ''
      },
      submitting: false,
      scrollHeight: 500
    }
  },
  computed: {
    totalAmount() {
      return this.selectedBills.reduce((sum, bill) => {
        return sum + (bill.paidAmount || bill.planAmount || 0)
      }, 0)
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

    getEmailPlaceholder() {
      return (this.selectedInvoiceInfo && this.selectedInvoiceInfo.email)
        ? this.selectedInvoiceInfo.email
        : '请输入收票邮箱'
    },

    goToMyRequests() {
      uni.navigateTo({
        url: '/pagesBusiness/invoice/my-requests'
      })
    },

    goSelectBills() {
      uni.navigateTo({
        url: '/pagesBusiness/invoice/bill-select?selected=' + JSON.stringify(this.selectedBills.map(b => b.id))
      })
    },

    removeBill(index) {
      this.selectedBills.splice(index, 1)
    },

    goSelectInvoiceInfo() {
      uni.navigateTo({
        url: '/pagesBusiness/invoice/invoice-info-list?select=true',
        events: {
          selectInvoiceInfo: (info) => {
            this.selectedInvoiceInfo = info
            if (this.formData.deliverType === '2' && info.email && !this.formData.buyerEmail) {
              this.formData.buyerEmail = info.email
            }
          }
        }
      })
    },

    async loadDefaultInvoiceInfo() {
      try {
        const res = await getDefaultInvoiceInfo()
        if (res.code === 200 && res.data) {
          this.selectedInvoiceInfo = res.data
          if (res.data.email) {
            this.formData.buyerEmail = res.data.email
          }
        }
      } catch (e) {
        console.error('加载默认开票信息失败', e)
      }
    },

    async handleSubmit() {
      if (this.selectedBills.length === 0) {
        uni.showToast({ title: '请至少选择一笔账单', icon: 'none' })
        return
      }

      if (!this.selectedInvoiceInfo) {
        uni.showToast({ title: '请选择开票信息', icon: 'none' })
        return
      }

      if (this.formData.deliverType === '2' && !this.formData.buyerEmail) {
        uni.showToast({ title: '请输入收票邮箱', icon: 'none' })
        return
      }

      if (this.formData.deliverType === '2') {
        const emailReg = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
        if (!emailReg.test(this.formData.buyerEmail)) {
          uni.showToast({ title: '请输入正确的邮箱地址', icon: 'none' })
          return
        }
      }

      this.submitting = true

      try {
        const data = {
          billIds: this.selectedBills.map(b => b.id),
          deliverType: this.formData.deliverType,
          buyerEmail: this.formData.deliverType === '2' ? this.formData.buyerEmail : null,
          invoiceInfoId: this.selectedInvoiceInfo.id,
          remark: this.formData.remark
        }

        const res = await createInvoiceRequest(data)

        if (res.code === 200) {
          uni.showToast({ title: '申请提交成功' })
          setTimeout(() => {
            uni.navigateBack()
          }, 1500)
        } else {
          uni.showToast({ title: res.message || '申请失败', icon: 'none' })
        }
      } catch (e) {
        console.error('提交申请失败:', e)
        uni.showToast({ title: '申请失败，请重试', icon: 'none' })
      } finally {
        this.submitting = false
      }
    }
  },
  onLoad(options) {
    if (options.selectedBills) {
      try {
        const selectedBills = JSON.parse(options.selectedBills)
        if (Array.isArray(selectedBills) && selectedBills.length > 0) {
          this.selectedBills = selectedBills
        }
      } catch (e) {
        console.error('解析已选账单失败:', e)
      }
    }

    this.loadDefaultInvoiceInfo()
  },
  onReady() {
    const sysInfo = uni.getSystemInfoSync()
    this.scrollHeight = sysInfo.windowHeight - 100
  }
}
</script>

<style lang="scss" scoped>
.invoice-request-page {
  min-height: 100vh;
  background: #F5F6FA;
  display: flex;
  flex-direction: column;
}

.page-scroll {
  flex: 1;
}

/* 顶部栏 */
.top-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20rpx 24rpx;
  background: #FFFFFF;
  margin-bottom: 16rpx;
}

.top-left-btn,
.top-right-btn {
  display: flex;
  align-items: center;
  padding: 16rpx 24rpx;
  border-radius: 32rpx;
  font-size: 24rpx;
  font-weight: 500;
}

.top-left-btn {
  background: #FFFFFF;
  border: 2rpx solid #2563EB;
  color: #2563EB;

  .btn-icon {
    font-size: 32rpx;
    font-weight: 600;
    margin-right: 8rpx;
  }
}

.top-left-btn:active {
  background: #EFF6FF;
}

.top-right-btn {
  background: linear-gradient(135deg, #F3F4F6, #E5E7EB);
  color: #374151;
}

/* 已选账单汇总 */
.summary-section {
  padding: 0 24rpx 16rpx;
}

.summary-card {
  background: linear-gradient(135deg, #2563EB, #3B82F6);
  border-radius: 16rpx;
  padding: 24rpx;
  display: flex;
  align-items: center;
  justify-content: space-between;
  box-shadow: 0 4rpx 12rpx rgba(37, 99, 235, 0.2);
}

.summary-label {
  font-size: 26rpx;
  color: rgba(255, 255, 255, 0.85);
}

.summary-amount-wrap {
  text-align: right;
}

.summary-amount {
  display: block;
  font-size: 36rpx;
  font-weight: 700;
  color: #FFFFFF;
}

.summary-count {
  display: block;
  font-size: 22rpx;
  color: rgba(255, 255, 255, 0.7);
  margin-top: 4rpx;
}

/* 已选账单列表 */
.selected-bills {
  padding: 0 24rpx 16rpx;
}

.bills-scroll {
  white-space: nowrap;
}

.bill-tag {
  display: inline-flex;
  align-items: center;
  background: #FFFFFF;
  border: 2rpx solid #E5E7EB;
  border-radius: 8rpx;
  padding: 12rpx 16rpx;
  margin-right: 12rpx;
}

.bill-no {
  font-size: 22rpx;
  color: #1F2937;
  margin-right: 12rpx;
}

.bill-amount {
  font-size: 24rpx;
  font-weight: 600;
  color: #10B981;
  margin-right: 12rpx;
}

.bill-remove {
  font-size: 24rpx;
  color: #EF4444;
  padding: 0 4rpx;
}

/* 开票信息区域 */
.invoice-info-section {
  padding: 16rpx 24rpx;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12rpx;
}

.section-title {
  font-size: 26rpx;
  font-weight: 600;
  color: #1F2937;
}

.section-action {
  font-size: 24rpx;
  color: #2563EB;
}

.info-card {
  background: #FFFFFF;
  border-radius: 12rpx;
  padding: 16rpx;
}

.info-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12rpx 0;
  border-bottom: 1rpx solid #F3F4F6;
}

.info-row:last-child {
  border-bottom: none;
}

.info-label {
  font-size: 24rpx;
  color: #6B7280;
  width: 140rpx;
  flex-shrink: 0;
}

.info-value {
  font-size: 24rpx;
  color: #1F2937;
  font-weight: 500;
  text-align: right;
  flex: 1;
  margin-left: 16rpx;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.type-tag {
  padding: 4rpx 12rpx;
  border-radius: 6rpx;
  font-size: 20rpx;

  &.company {
    background: #e6f7ff;
    color: #1890ff;
  }

  &.personal {
    background: #f6ffed;
    color: #52c41a;
  }
}

.empty-info {
  background: #FFFFFF;
  border-radius: 12rpx;
  padding: 32rpx;
  text-align: center;

  .empty-text {
    display: block;
    font-size: 26rpx;
    color: #9CA3AF;
    margin-bottom: 12rpx;
  }

  .empty-action {
    display: inline-block;
    font-size: 24rpx;
    color: #2563EB;
    padding: 10rpx 24rpx;
    border: 2rpx solid #2563EB;
    border-radius: 32rpx;
  }
}

/* 交付方式 */
.deliver-section {
  padding: 16rpx 24rpx;
}

.deliver-options {
  display: flex;
  gap: 12rpx;
}

.deliver-option {
  flex: 1;
  background: #FFFFFF;
  border: 2rpx solid #E5E7EB;
  border-radius: 12rpx;
  padding: 24rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.deliver-option.active {
  border-color: #2563EB;
  background: #EFF6FF;
}

.option-icon {
  font-size: 36rpx;
  margin-bottom: 8rpx;
}

.option-text {
  font-size: 24rpx;
  color: #1F2937;
}

.email-input-wrap {
  margin-top: 16rpx;
  padding: 16rpx;
  background: #FFFFFF;
  border-radius: 12rpx;
  border: 2rpx solid #E5E7EB;
}

.email-label {
  font-size: 24rpx;
  color: #6B7280;
  margin-bottom: 8rpx;
  display: block;
}

.email-input {
  width: 100%;
  background: #F9FAFB;
  border: 2rpx solid #E5E7EB;
  border-radius: 8rpx;
  padding: 20rpx 16rpx;
  font-size: 28rpx;
  box-sizing: border-box;
  color: #1F2937;
}

/* 备注 */
.remark-section {
  padding: 16rpx 24rpx;
}

.remark-input {
  width: 100%;
  background: #FFFFFF;
  border: 2rpx solid #E5E7EB;
  border-radius: 12rpx;
  padding: 16rpx;
  font-size: 24rpx;
  min-height: 120rpx;
  box-sizing: border-box;
}

/* 提交按钮 */
.submit-section {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  padding: 24rpx 32rpx;
  background: #FFFFFF;
  box-shadow: 0 -4rpx 16rpx rgba(0, 0, 0, 0.08);
  z-index: 100;
}

.submit-btn {
  width: 100%;
  height: 88rpx;
  background: #2563EB;
  border-radius: 12rpx;
  color: #FFFFFF;
  font-size: 32rpx;
  font-weight: 600;
  border: none;
}

.submit-btn[disabled] {
  background: #9CA3AF;
}
</style>
