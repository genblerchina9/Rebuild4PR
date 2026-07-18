<template>
  <view class="invoice-request-page">
    <!-- ========== 紫色渐变标题头 ========== -->
    <view class="grad-head" :style="{ paddingTop: (statusBarPx + 12) + 'px' }">
      <view class="decor"></view>
      <view class="head-back" @tap="goBack">
        <AppIcon name="arrowLeft" color="#FFFFFF" :size="40" />
      </view>
      <view class="g-title">申请开票</view>
      <view class="g-sub">选择已结账账单，提交开票申请</view>
      <view class="head-actions">
        <view class="head-btn" @tap="goSelectBills">
          <AppIcon name="plus" color="#FFFFFF" :size="28" />
          <text>添加账单</text>
        </view>
        <view class="head-btn" @tap="goToMyRequests">
          <text>开票记录</text>
        </view>
      </view>
    </view>

    <scroll-view
      scroll-y
      class="page-scroll"
      :style="{ height: scrollHeight + 'px' }"
    >

      <!-- ========== 已选账单汇总 ========== -->
      <view class="summary-card">
        <view class="summary-left">
          <text class="summary-label">已选账单</text>
          <text class="summary-count">{{ selectedBills.length }} 笔</text>
        </view>
        <text class="summary-amount">¥{{ formatMoney(totalAmount) }}</text>
      </view>

      <!-- 已选账单标签 -->
      <view class="selected-bills" v-if="selectedBills.length > 0">
        <scroll-view scroll-x class="bills-scroll" :show-scrollbar="false">
          <view class="bill-tag" v-for="(bill, index) in selectedBills" :key="bill.id">
            <text class="bill-no">{{ bill.billNo }}</text>
            <text class="bill-amount">¥{{ formatMoney(bill.paidAmount || bill.planAmount) }}</text>
            <AppIcon name="close" color="#9AA3B2" :size="24" @tap="removeBill(index)" />
          </view>
        </scroll-view>
      </view>

      <!-- ========== 开票信息 ========== -->
      <view class="card">
        <view class="card-head">
          <text class="card-title">发票抬头</text>
          <view class="card-action" @tap="goSelectInvoiceInfo">
            <text>{{ selectedInvoiceInfo ? '更换' : '选择' }}</text>
            <AppIcon name="arrowRight" color="#C7C7CC" :size="24" />
          </view>
        </view>

        <view v-if="selectedInvoiceInfo" class="info-card">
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

        <view v-else class="empty-info" @tap="goSelectInvoiceInfo">
          <text class="empty-text">请选择开票信息</text>
          <view class="empty-action">
            <AppIcon name="plus" color="#2563EB" :size="28" />
            <text>新增开票信息</text>
          </view>
        </view>
      </view>

      <!-- ========== 交付方式 ========== -->
      <view class="card">
        <view class="card-title">交付方式</view>
        <view class="grid2">
          <view
            class="deliver-cell"
            :class="{ on: formData.deliverType === '1' }"
            @tap="formData.deliverType = '1'"
          >
            <AppIcon name="weixin" :color="formData.deliverType === '1' ? '#2563EB' : '#3C3C43'" :size="40" />
            <text class="deliver-text">微信卡包</text>
          </view>
          <view
            class="deliver-cell"
            :class="{ on: formData.deliverType === '2' }"
            @tap="formData.deliverType = '2'"
          >
            <AppIcon name="email" :color="formData.deliverType === '2' ? '#2563EB' : '#3C3C43'" :size="40" />
            <text class="deliver-text">邮箱</text>
          </view>
        </view>
        <view v-if="formData.deliverType === '2'" class="email-wrap">
          <text class="form-label">接收邮箱地址</text>
          <input
            class="form-input"
            type="text"
            :placeholder="getEmailPlaceholder()"
            placeholder-class="ph"
            v-model="formData.buyerEmail"
          />
        </view>
      </view>

      <!-- ========== 备注 ========== -->
      <view class="card">
        <view class="card-title">备注 <text class="optional">(选填)</text></view>
        <textarea
          class="remark-input"
          placeholder="请输入备注信息（选填）"
          placeholder-class="ph"
          v-model="formData.remark"
          maxlength="200"
        />
      </view>

      <view style="height: 200rpx;"></view>
    </scroll-view>

    <!-- ========== 底部提交 ========== -->
    <view class="bottom-bar">
      <view
        class="submit-btn"
        :class="{ disabled: submitting || selectedBills.length === 0 }"
        @tap="handleSubmit"
      >
        <text>{{ submitting ? '提交中...' : '提交申请' }}</text>
      </view>
    </view>
  </view>
</template>

<script>
import { createInvoiceRequest, getDefaultInvoiceInfo } from '../api/invoice'

export default {
  data() {
    return {
      statusBarPx: 0,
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

    goBack() {
      uni.navigateBack()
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
    this.statusBarPx = sysInfo.statusBarHeight || 0
    // 头部较高 + 底部操作栏
    this.scrollHeight = sysInfo.windowHeight - 230
  }
}
</script>

<style lang="scss" scoped>
.invoice-request-page {
  min-height: 100vh;
  background: #F4F6FB;
  display: flex;
  flex-direction: column;
}

/* ========== 紫色渐变标题头 ========== */
.grad-head {
  position: relative;
  background: linear-gradient(160deg, #9B8CFF 0%, #722ED1 100%);
  padding: 16rpx 36rpx 40rpx;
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
.head-back {
  position: relative;
  z-index: 2;
  width: 64rpx; height: 64rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}
.back-arrow {
  font-size: 56rpx;
  color: #fff;
  font-weight: 300;
  line-height: 1;
}
.g-title {
  font-size: 42rpx;
  font-weight: 800;
  color: #fff;
  position: relative;
  z-index: 2;
  margin-top: 8rpx;
}
.g-sub {
  font-size: 24rpx;
  color: rgba(255,255,255,0.85);
  margin-top: 10rpx;
  position: relative;
  z-index: 2;
}
.head-actions {
  display: flex;
  gap: 16rpx;
  margin-top: 24rpx;
  position: relative;
  z-index: 2;
}
.head-btn {
  display: inline-flex;
  align-items: center;
  gap: 6rpx;
  padding: 12rpx 26rpx;
  background: rgba(255,255,255,0.22);
  border-radius: 32rpx;
  font-size: 24rpx;
  color: #fff;
  font-weight: 500;
}
.head-btn-icon {
  font-size: 28rpx;
  font-weight: 600;
}

.page-scroll {
  flex: 1;
}

/* ========== 汇总卡 ========== */
.summary-card {
  margin: 24rpx 28rpx 0;
  background: linear-gradient(135deg, #9B8CFF, #722ED1);
  border-radius: 28rpx;
  padding: 32rpx;
  display: flex;
  align-items: center;
  justify-content: space-between;
  box-shadow: 0 12rpx 32rpx rgba(114,46,209,0.25);
}
.summary-left {
  display: flex;
  flex-direction: column;
}
.summary-label {
  font-size: 26rpx;
  color: rgba(255,255,255,0.88);
}
.summary-count {
  font-size: 24rpx;
  color: rgba(255,255,255,0.75);
  margin-top: 6rpx;
}
.summary-amount {
  font-size: 48rpx;
  font-weight: 800;
  color: #fff;
}

/* ========== 已选账单标签 ========== */
.selected-bills {
  padding: 20rpx 28rpx 0;
}
.bills-scroll {
  white-space: nowrap;
}
.bill-tag {
  display: inline-flex;
  align-items: center;
  background: #fff;
  border: 1.5rpx solid #E5E8EE;
  border-radius: 12rpx;
  padding: 12rpx 18rpx;
  margin-right: 12rpx;
}
.bill-no {
  font-size: 22rpx;
  color: #1A1F36;
  margin-right: 12rpx;
}
.bill-amount {
  font-size: 24rpx;
  font-weight: 600;
  color: #33A45E;
  margin-right: 12rpx;
}
.bill-remove {
  font-size: 24rpx;
  color: #F5483B;
  padding: 0 4rpx;
}

/* ========== 分组卡片 ========== */
.card {
  background: #fff;
  border-radius: 32rpx;
  margin: 24rpx 28rpx;
  padding: 32rpx;
  box-shadow: 0 8rpx 28rpx rgba(28,34,48,0.05);
}
.card-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24rpx;
}
.card-title {
  font-size: 30rpx;
  font-weight: 700;
  color: #1A1F36;
  display: flex;
  align-items: center;
  margin-bottom: 24rpx;
}
.card-head .card-title {
  margin-bottom: 0;
}
.card-title::before {
  content: '';
  width: 8rpx; height: 28rpx;
  background: #722ED1;
  border-radius: 6rpx;
  margin-right: 14rpx;
}
.card-action {
  font-size: 24rpx;
  color: #722ED1;
  font-weight: 500;
}
.optional {
  color: #B8BFCC;
  font-weight: 400;
  font-size: 24rpx;
}

/* ========== 开票信息 ========== */
.info-card {
  background: #FAFBFC;
  border: 1.5rpx solid #E5E8EE;
  border-radius: 12rpx;
  padding: 8rpx 24rpx;
}
.info-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20rpx 0;
  border-bottom: 1rpx solid #F2F4F8;
}
.info-row:last-child {
  border-bottom: none;
}
.info-label {
  font-size: 26rpx;
  color: #9AA3B2;
  width: 140rpx;
  flex-shrink: 0;
}
.info-value {
  font-size: 26rpx;
  color: #1A1F36;
  font-weight: 500;
  text-align: right;
  flex: 1;
  margin-left: 16rpx;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.type-tag {
  padding: 6rpx 16rpx;
  border-radius: 8rpx;
  font-size: 22rpx;
  font-weight: 500;
}
.type-tag.company {
  background: #EBF3FF;
  color: #3B6FE0;
}
.type-tag.personal {
  background: #EAFBEF;
  color: #33A45E;
}

.empty-info {
  background: #FAFBFC;
  border: 1.5rpx dashed #C5CBD6;
  border-radius: 12rpx;
  padding: 36rpx;
  text-align: center;
}
.empty-text {
  display: block;
  font-size: 26rpx;
  color: #9AA3B2;
  margin-bottom: 16rpx;
}
.empty-action {
  display: inline-flex;
  align-items: center;
  gap: 6rpx;
  font-size: 24rpx;
  color: #722ED1;
  padding: 12rpx 28rpx;
  border: 1.5rpx solid #722ED1;
  border-radius: 32rpx;
  font-weight: 500;
}

/* ========== 交付方式九宫格 ========== */
.grid2 {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 16rpx;
}
.deliver-cell {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 10rpx;
  padding: 32rpx 12rpx;
  border: 1.5rpx solid #E5E8EE;
  border-radius: 12rpx;
  background: #FAFBFC;
}
.deliver-cell.on {
  background: #F3EEFF;
  border-color: #722ED1;
}
.deliver-emoji {
  font-size: 44rpx;
}
.deliver-text {
  font-size: 26rpx;
  color: #5A6273;
}
.deliver-cell.on .deliver-text {
  color: #722ED1;
  font-weight: 600;
}

.email-wrap {
  margin-top: 24rpx;
}
.form-label {
  display: block;
  font-size: 26rpx;
  font-weight: 500;
  color: #5A6273;
  margin-bottom: 14rpx;
}
.form-input {
  width: 100%;
  height: 88rpx;
  border: 1.5rpx solid #E5E8EE;
  border-radius: 12rpx;
  padding: 0 24rpx;
  font-size: 28rpx;
  color: #1A1F36;
  background: #FAFBFC;
  box-sizing: border-box;
}
.ph {
  color: #B8BFCC;
  font-size: 28rpx;
}

/* ========== 备注 ========== */
.remark-input {
  width: 100%;
  background: #FAFBFC;
  border: 1.5rpx solid #E5E8EE;
  border-radius: 12rpx;
  padding: 20rpx 24rpx;
  font-size: 26rpx;
  color: #1A1F36;
  min-height: 120rpx;
  box-sizing: border-box;
}

/* ========== 底部操作栏 ========== */
.bottom-bar {
  position: fixed;
  bottom: 0; left: 0; right: 0;
  background: #fff;
  padding: 20rpx 36rpx;
  padding-bottom: calc(20rpx + env(safe-area-inset-bottom));
  box-shadow: 0 -4rpx 16rpx rgba(0,0,0,0.06);
  z-index: 100;
}
.submit-btn {
  width: 100%;
  height: 92rpx;
  background: linear-gradient(135deg, #9B8CFF, #722ED1);
  border-radius: 14rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 30rpx;
  font-weight: 600;
  box-shadow: 0 8rpx 20rpx rgba(114,46,209,0.28);
}
.submit-btn.disabled {
  opacity: 0.5;
}
</style>
