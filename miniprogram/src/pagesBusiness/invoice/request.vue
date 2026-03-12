<template>
  <view class="invoice-request-page">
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
          <text class="bill-amount">¥{{ formatMoney(bill.paidAmount) }}</text>
          <text class="bill-remove" @tap="removeBill(index)">&#10005;</text>
        </view>
      </scroll-view>
    </view>

    <!-- 添加账单按钮 -->
    <view class="add-bill-section">
      <view class="add-bill-btn" @tap="goSelectBills">
        <text class="add-icon">+</text>
        <text class="add-text">添加账单</text>
      </view>
    </view>

    <!-- 发票抬头信息（只读） -->
    <view class="invoice-info-section" v-if="merchantInfo.titleType">
      <view class="section-title">发票抬头信息</view>
      <view class="info-card">
        <view class="info-row">
          <text class="info-label">抬头类型</text>
          <text class="info-value">{{ merchantInfo.titleType === 1 ? '个人' : '单位' }}</text>
        </view>
        <view class="info-row" v-if="merchantInfo.buyerName">
          <text class="info-label">发票抬头</text>
          <text class="info-value">{{ merchantInfo.buyerName }}</text>
        </view>
        <view class="info-row" v-if="merchantInfo.buyerTaxNo">
          <text class="info-label">纳税人识别号</text>
          <text class="info-value">{{ merchantInfo.buyerTaxNo }}</text>
        </view>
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
        <input
          class="email-input"
          type="text"
          placeholder="请输入收票邮箱"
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

    <!-- 提交按钮 -->
    <view class="submit-section">
      <button class="submit-btn" :disabled="submitting || selectedBills.length === 0" @tap="handleSubmit">
        <text v-if="!submitting">提交申请</text>
        <text v-else>提交中...</text>
      </button>
    </view>

    <!-- 空状态提示 -->
    <view class="empty-state" v-if="selectedBills.length === 0">
      <text class="empty-icon">&#128196;</text>
      <text class="empty-text">请先添加已付款账单</text>
    </view>
  </view>
</template>

<script>
import { ref, reactive, computed } from 'vue'
import { createInvoiceRequest } from '../api/invoice'
import { getPaymentPlansByContract } from '../api/paymentPlan'

export default {
  data() {
    return {
      selectedBills: [],
      merchantInfo: {
        titleType: 1,
        buyerName: '',
        buyerTaxNo: ''
      },
      formData: {
        deliverType: '1',
        buyerEmail: '',
        remark: ''
      },
      submitting: false
    }
  },
  computed: {
    totalAmount() {
      return this.selectedBills.reduce((sum, bill) => {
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

    // 去选择账单
    goSelectBills() {
      uni.navigateTo({
        url: '/pagesBusiness/invoice/bill-select?selected=' + JSON.stringify(this.selectedBills.map(b => b.id))
      })
    },

    // 移除账单
    removeBill(index) {
      this.selectedBills.splice(index, 1)
    },

    // 加载商户发票信息
    async loadMerchantInfo() {
      // TODO: 从商户信息接口获取
      // 暂时使用模拟数据
      this.merchantInfo = {
        titleType: 1,
        buyerName: '个人',
        buyerTaxNo: ''
      }
    },

    // 提交申请
    async handleSubmit() {
      if (this.selectedBills.length === 0) {
        uni.showToast({ title: '请至少选择一笔账单', icon: 'none' })
        return
      }

      if (this.formData.deliverType === '2' && !this.formData.buyerEmail) {
        uni.showToast({ title: '请输入收票邮箱', icon: 'none' })
        return
      }

      // 验证邮箱格式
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
          remark: this.formData.remark
        }

        if (this.formData.deliverType === '2') {
          data.buyerEmail = this.formData.buyerEmail
        }

        const res = await createInvoiceRequest(data)

        if (res.code === 200) {
          uni.showToast({ title: '申请提交成功' })

          // 清空表单
          this.selectedBills = []
          this.formData.buyerEmail = ''
          this.formData.remark = ''

          // 延迟返回列表页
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
    // 检查是否从账单选择页面返回
    if (options.selectedBills) {
      try {
        const selectedBills = JSON.parse(options.selectedBills)
        if (Array.isArray(selectedBills) && selectedBills.length > 0) {
          // 从页面参数或缓存获取已选账单详情
          // 这里简化处理，实际应该从缓存或重新接口获取
          this.selectedBills = selectedBills.map(id => ({ id }))
        }
      } catch (e) {
        console.error('解析已选账单失败:', e)
      }
    }

    this.loadMerchantInfo()
  }
}
</script>

<style lang="scss" scoped>
.invoice-request-page {
  min-height: 100vh;
  background: #F5F6FA;
  padding-bottom: 120rpx;
}

.summary-section {
  padding: 24rpx 32rpx;
}

.summary-card {
  background: linear-gradient(135deg, #2563EB, #3B82F6);
  border-radius: 24rpx;
  padding: 32rpx;
  display: flex;
  align-items: center;
  justify-content: space-between;
  box-shadow: 0 8rpx 24rpx rgba(37, 99, 235, 0.2);
}

.summary-label {
  font-size: 28rpx;
  color: rgba(255, 255, 255, 0.85);
}

.summary-amount-wrap {
  text-align: right;
}

.summary-amount {
  display: block;
  font-size: 48rpx;
  font-weight: 700;
  color: #FFFFFF;
}

.summary-count {
  display: block;
  font-size: 22rpx;
  color: rgba(255, 255, 255, 0.7);
  margin-top: 4rpx;
}

.selected-bills {
  padding: 16rpx 32rpx;
}

.bills-scroll {
  white-space: nowrap;
}

.bill-tag {
  display: inline-flex;
  align-items: center;
  background: #FFFFFF;
  border: 2rpx solid #E5E7EB;
  border-radius: 12rpx;
  padding: 16rpx 24rpx;
  margin-right: 16rpx;
}

.bill-no {
  font-size: 24rpx;
  color: #1F2937;
  margin-right: 16rpx;
}

.bill-amount {
  font-size: 26rpx;
  font-weight: 600;
  color: #10B981;
  margin-right: 16rpx;
}

.bill-remove {
  font-size: 28rpx;
  color: #EF4444;
  padding: 0 8rpx;
}

.add-bill-section {
  padding: 0 32rpx 24rpx;
}

.add-bill-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  background: #FFFFFF;
  border: 2rpx dashed #2563EB;
  border-radius: 16rpx;
  padding: 32rpx;
}

.add-icon {
  font-size: 48rpx;
  color: #2563EB;
  margin-right: 8rpx;
}

.add-text {
  font-size: 28rpx;
  color: #2563EB;
  font-weight: 600;
}

.invoice-info-section,
.deliver-section,
.remark-section {
  padding: 24rpx 32rpx;
}

.section-title {
  font-size: 28rpx;
  font-weight: 600;
  color: #1F2937;
  margin-bottom: 16rpx;
}

.info-card {
  background: #FFFFFF;
  border-radius: 16rpx;
  padding: 24rpx;
}

.info-row {
  display: flex;
  justify-content: space-between;
  padding: 16rpx 0;
  border-bottom: 1rpx solid #F3F4F6;
}

.info-row:last-child {
  border-bottom: none;
}

.info-label {
  font-size: 26rpx;
  color: #6B7280;
}

.info-value {
  font-size: 26rpx;
  color: #1F2937;
  font-weight: 500;
  text-align: right;
}

.deliver-options {
  display: flex;
  gap: 16rpx;
}

.deliver-option {
  flex: 1;
  background: #FFFFFF;
  border: 2rpx solid #E5E7EB;
  border-radius: 16rpx;
  padding: 32rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12rpx;
}

.deliver-option.active {
  border-color: #2563EB;
  background: #EFF6FF;
}

.option-icon {
  font-size: 48rpx;
}

.option-text {
  font-size: 26rpx;
  color: #1F2937;
}

.email-input-wrap {
  margin-top: 16rpx;
}

.email-input {
  background: #FFFFFF;
  border: 2rpx solid #E5E7EB;
  border-radius: 12rpx;
  padding: 24rpx;
  font-size: 26rpx;
}

.remark-input {
  background: #FFFFFF;
  border: 2rpx solid #E5E7EB;
  border-radius: 16rpx;
  padding: 24rpx;
  font-size: 26rpx;
  min-height: 160rpx;
}

.submit-section {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  padding: 24rpx 32rpx;
  background: #FFFFFF;
  box-shadow: 0 -4rpx 16rpx rgba(0, 0, 0, 0.05);
}

.submit-btn {
  width: 100%;
  height: 88rpx;
  background: #2563EB;
  border-radius: 16rpx;
  color: #FFFFFF;
  font-size: 32rpx;
  font-weight: 600;
  border: none;
}

.submit-btn[disabled] {
  background: #9CA3AF;
}

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding-top: 200rpx;
}

.empty-icon {
  font-size: 120rpx;
  margin-bottom: 24rpx;
}

.empty-text {
  font-size: 28rpx;
  color: #9CA3AF;
}
</style>
