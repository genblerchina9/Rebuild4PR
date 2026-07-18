<template>
  <view class="pay-submit-page">
    <scroll-view
      scroll-y
      class="page-scroll"
      :style="{ height: scrollHeight + 'px' }"
    >
      <!-- 账单信息卡片 -->
      <view class="bill-info-card">
        <view class="card-title">账单信息</view>
        <view class="info-row">
          <text class="label">账单编号</text>
          <text class="value">{{ billInfo.billNo || '-' }}</text>
        </view>
        <view class="info-row">
          <text class="label">应收金额</text>
          <text class="value amount">¥{{ formatMoney(billInfo.planAmount) }}</text>
        </view>
        <view class="info-row">
          <text class="label">已收金额</text>
          <text class="value">¥{{ formatMoney(billInfo.paidAmount) }}</text>
        </view>
        <view class="info-row highlight">
          <text class="label">欠款金额</text>
          <text class="value amount-owed">¥{{ formatMoney(owedAmount) }}</text>
        </view>
      </view>

      <!-- 付款信息表单 -->
      <view class="form-section">
        <view class="section-title">付款信息</view>

        <view class="form-item">
          <text class="form-label">付款金额 <text class="required">*</text></text>
          <input
            class="form-input"
            type="digit"
            v-model="form.paidAmount"
            placeholder="请输入付款金额"
          />
        </view>

        <view class="form-item">
          <text class="form-label">付款日期 <text class="required">*</text></text>
          <picker mode="date" :value="form.paidDate" @change="onDateChange">
            <view class="form-input picker">
              {{ form.paidDate || '请选择付款日期' }}
            </view>
          </picker>
        </view>

        <view class="form-item">
          <text class="form-label">付款方式 <text class="required">*</text></text>
          <picker :range="paymentMethods" range-key="label" @change="onMethodChange">
            <view class="form-input picker">
              {{ selectedMethodLabel || '请选择付款方式' }}
            </view>
          </picker>
        </view>

        <view class="form-item">
          <text class="form-label">付款凭证 <text class="required">*</text></text>
          <view class="upload-area">
            <view
              v-for="(img, idx) in form.images"
              :key="idx"
              class="upload-item"
            >
              <image :src="img" mode="aspectFill" class="upload-img" />
              <view class="upload-delete" @tap="deleteImage(idx)">
                <AppIcon name="close" color="#FFFFFF" :size="28" />
              </view>
            </view>
            <view
              v-if="form.images.length < 3"
              class="upload-btn"
              @tap="chooseImage"
            >
              <AppIcon name="plus" color="#9AA3B2" :size="56" />
              <text class="upload-text">上传凭证</text>
              <text class="upload-hint">最多3张</text>
            </view>
          </view>
        </view>

        <view class="form-item">
          <text class="form-label">备注说明</text>
          <textarea
            class="form-textarea"
            v-model="form.remark"
            placeholder="请输入备注（选填）"
            maxlength="200"
          />
        </view>
      </view>

      <view style="height: 120rpx;"></view>
    </scroll-view>

    <!-- 底部提交按钮 -->
    <view class="submit-section">
      <button class="submit-btn" @tap="handleSubmit" :disabled="submitting">
        {{ submitting ? '提交中...' : '提交付款凭证' }}
      </button>
    </view>
  </view>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { submitVoucher } from '../api/paymentVoucher'
import { formatMoney } from '@/utils/format'
import { BASE_URL } from '@/utils/request'

var planId = ref('')
var billInfo = ref({})
var form = ref({
  paidAmount: '',
  paidDate: '',
  paymentMethod: '',
  images: [],
  remark: ''
})
var submitting = ref(false)
var scrollHeight = ref(500)

var paymentMethods = [
  { value: 'WECHAT', label: '微信' },
  { value: 'ALIPAY', label: '支付宝' },
  { value: 'BANK', label: '银行转账' },
  { value: 'CASH', label: '现金' }
]

var owedAmount = computed(() => {
  return Math.max(0, (Number(billInfo.value.planAmount) || 0) - (Number(billInfo.value.paidAmount) || 0))
})

var selectedMethodLabel = computed(() => {
  var method = paymentMethods.find(m => m.value === form.value.paymentMethod)
  return method ? method.label : ''
})

onLoad(function(query) {
  planId.value = query.planId
  // 直接从 URL 参数读取账单信息
  billInfo.value = {
    billNo: query.billNo || '',
    planAmount: Number(query.planAmount) || 0,
    paidAmount: Number(query.paidAmount) || 0
  }
  // 默认填充欠款金额
  form.value.paidAmount = owedAmount.value.toFixed(2)
})

onMounted(function() {
  var sysInfo = uni.getSystemInfoSync()
  scrollHeight.value = sysInfo.windowHeight - 100
})

function onDateChange(e) {
  form.value.paidDate = e.detail.value
}

function onMethodChange(e) {
  form.value.paymentMethod = paymentMethods[e.detail.value].value
}

async function chooseImage() {
  try {
    var res = await uni.chooseImage({
      count: 3 - form.value.images.length,
      sizeType: ['compressed'],
      sourceType: ['album', 'camera']
    })

    // 上传图片
    uni.showLoading({ title: '上传中...' })
    for (var i = 0; i < res.tempFilePaths.length; i++) {
      try {
        var uploadRes = await uploadFile(res.tempFilePaths[i])
        // 存储完整 URL 用于显示（后端 context-path 是 /api）
        var fullUrl = BASE_URL + uploadRes.url
        form.value.images.push(fullUrl)
      } catch (e) {
        uni.showToast({ title: '图片上传失败', icon: 'none' })
      }
    }
    uni.hideLoading()
  } catch (e) {
    // 用户取消选择
  }
}

function uploadFile(filePath) {
  return new Promise((resolve, reject) => {
    var token = uni.getStorageSync('token')
    uni.uploadFile({
      url: BASE_URL + '/file/upload',
      filePath: filePath,
      name: 'file',
      header: {
        'Authorization': 'Bearer ' + token
      },
      success: (res) => {
        var data = JSON.parse(res.data)
        if (data.code === 200) {
          resolve(data.data)
        } else {
          reject(new Error(data.message))
        }
      },
      fail: reject
    })
  })
}

function deleteImage(idx) {
  form.value.images.splice(idx, 1)
}

async function handleSubmit() {
  // 表单校验
  if (!form.value.paidAmount || Number(form.value.paidAmount) <= 0) {
    uni.showToast({ title: '请输入付款金额', icon: 'none' })
    return
  }
  if (!form.value.paidDate) {
    uni.showToast({ title: '请选择付款日期', icon: 'none' })
    return
  }
  if (!form.value.paymentMethod) {
    uni.showToast({ title: '请选择付款方式', icon: 'none' })
    return
  }
  if (form.value.images.length === 0) {
    uni.showToast({ title: '请上传付款凭证', icon: 'none' })
    return
  }

  submitting.value = true
  try {
    // 从完整 URL 提取相对路径（去掉域名部分）
    var imageUrl = form.value.images[0]
    var relativeUrl = imageUrl.replace(BASE_URL, '')

    var dto = {
      planId: planId.value,
      paidAmount: Number(form.value.paidAmount),
      paidDate: form.value.paidDate,
      paymentMethod: form.value.paymentMethod,
      fileUrl: relativeUrl,  // 提交相对路径给后端
      fileName: '付款凭证.jpg',
      remark: form.value.remark
    }

    await submitVoucher(dto)
    uni.showToast({ title: '提交成功', icon: 'success' })
    setTimeout(() => {
      uni.navigateBack()
    }, 1500)
  } catch (e) {
    uni.showToast({ title: '提交失败', icon: 'none' })
  } finally {
    submitting.value = false
  }
}
</script>

<style lang="scss" scoped>
.pay-submit-page {
  min-height: 100vh;
  background-color: $bg-page;
  display: flex;
  flex-direction: column;
}

.page-scroll {
  flex: 1;
}

// 账单信息卡片
.bill-info-card {
  margin: 24rpx 32rpx;
  padding: 28rpx;
  background: $bg-card;
  border-radius: $radius-md;
  box-shadow: $shadow-card;

  .card-title {
    font-size: 28rpx;
    font-weight: 600;
    color: $text-primary;
    margin-bottom: 16rpx;
  }

  .info-row {
    display: flex;
    justify-content: space-between;
    padding: 12rpx 0;
    border-bottom: 2rpx solid $bg-page;

    &:last-child {
      border-bottom: none;
    }

    &.highlight {
      background: linear-gradient(135deg, #FFF8E6, #FFEDD5);
      margin: 8rpx -28rpx 0;
      padding: 16rpx 28rpx;
      border-radius: $radius-sm;
      border-bottom: none;
    }

    .label {
      font-size: 26rpx;
      color: $text-secondary;
    }

    .value {
      font-size: 26rpx;
      font-weight: 500;
      color: $text-primary;

      &.amount {
        font-size: 28rpx;
        font-weight: 600;
      }

      &.amount-owed {
        font-size: 32rpx;
        font-weight: 700;
        color: $color-danger;
      }
    }
  }
}

// 表单区域
.form-section {
  margin: 0 32rpx 24rpx;
  padding: 28rpx;
  background: $bg-card;
  border-radius: $radius-md;
  box-shadow: $shadow-card;

  .section-title {
    font-size: 28rpx;
    font-weight: 600;
    color: $text-primary;
    margin-bottom: 24rpx;
  }

  .form-item {
    margin-bottom: 24rpx;

    &:last-child {
      margin-bottom: 0;
    }

    .form-label {
      display: block;
      font-size: 26rpx;
      color: $text-primary;
      margin-bottom: 12rpx;

      .required {
        color: $color-danger;
        margin-left: 4rpx;
      }
    }

    .form-input {
      width: 100%;
      padding: 20rpx 24rpx;
      background: $bg-page;
      border: 2rpx solid $border-color;
      border-radius: $radius-sm;
      font-size: 28rpx;
      color: $text-primary;

      &.picker {
        display: flex;
        align-items: center;
        color: $text-primary;
      }
    }

    .form-textarea {
      width: 100%;
      min-height: 120rpx;
      padding: 20rpx 24rpx;
      background: $bg-page;
      border: 2rpx solid $border-color;
      border-radius: $radius-sm;
      font-size: 28rpx;
      color: $text-primary;
    }
  }
}

// 上传区域
.upload-area {
  display: flex;
  flex-wrap: wrap;
  gap: 16rpx;
}

.upload-item {
  position: relative;
  width: 160rpx;
  height: 160rpx;

  .upload-img {
    width: 100%;
    height: 100%;
    border-radius: $radius-sm;
  }

  .upload-delete {
    position: absolute;
    top: -8rpx;
    right: -8rpx;
    width: 40rpx;
    height: 40rpx;
    background: $color-danger;
    color: #fff;
    border-radius: 50%;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 32rpx;
    line-height: 1;
  }
}

.upload-btn {
  width: 160rpx;
  height: 160rpx;
  background: $bg-page;
  border: 2rpx dashed $border-color;
  border-radius: $radius-sm;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;

  .upload-icon {
    font-size: 48rpx;
    color: $text-muted;
    line-height: 1;
  }

  .upload-text {
    font-size: 22rpx;
    color: $text-muted;
    margin-top: 8rpx;
  }

  .upload-hint {
    font-size: 20rpx;
    color: $text-muted;
    margin-top: 4rpx;
  }
}

// 底部提交区域
.submit-section {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  padding: 24rpx 32rpx;
  background: $bg-card;
  box-shadow: 0 -4rpx 16rpx rgba(0,0,0,0.08);
  z-index: 100;

  .submit-btn {
    width: 100%;
    height: 88rpx;
    background: $brand-primary;
    color: #fff;
    border-radius: $radius-md;
    font-size: 32rpx;
    font-weight: 600;
    border: none;

    &[disabled] {
      opacity: 0.6;
    }
  }
}
</style>
