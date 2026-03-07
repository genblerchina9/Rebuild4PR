<template>
  <view class="form-page">
    <scroll-view scroll-y class="form-scroll" :style="{ height: scrollHeight + 'px' }">
      <!-- 表单 -->
      <view class="section-card">
        <view class="section-header">
          <text class="section-title">{{ isEdit ? '修改销售数据' : '填报今日销售' }}</text>
        </view>

        <!-- 商户选择（商户身份且有多个商户时显示） -->
        <view v-if="showMerchantSelect" class="form-item">
          <text class="form-label">商户</text>
          <view class="form-picker" @click="showMerchantPicker">
            <text :class="{ placeholder: !form.merchantName }">
              {{ form.merchantName || '请选择商户' }}
            </text>
            <text class="picker-arrow">&#x203A;</text>
          </view>
        </view>

        <!-- 合同选择（商户身份且有多个合同时显示） -->
        <view v-if="showContractSelect" class="form-item">
          <text class="form-label">合同</text>
          <view class="form-picker" @click="showContractPicker">
            <text :class="{ placeholder: !form.contractNo }">
              {{ form.contractNo || '请选择合同' }}
            </text>
            <text class="picker-arrow">&#x203A;</text>
          </view>
        </view>

        <!-- 日期 -->
        <view class="form-item">
          <text class="form-label">上报日期</text>
          <picker v-if="!isEdit" mode="date" :value="form.reportDate" @change="onDateChange">
            <view class="form-picker">
              <text :class="{ placeholder: !form.reportDate }">
                {{ form.reportDate || '请选择日期' }}
              </text>
              <text class="picker-arrow">&#x203A;</text>
            </view>
          </picker>
          <view v-else class="form-value-static">
            <text>{{ form.reportDate }}</text>
          </view>
        </view>

        <!-- 销售金额 -->
        <view class="form-item">
          <text class="form-label">销售金额 (元)</text>
          <view class="amount-input-wrap">
            <text class="amount-prefix">&#xA5;</text>
            <input
              v-model="form.salesAmount"
              type="digit"
              class="amount-input"
              placeholder="请输入今日销售金额"
              :focus="!isEdit"
            />
          </view>
        </view>

        <!-- 备注 -->
        <view class="form-item">
          <text class="form-label">备注说明 <text class="optional">(选填)</text></text>
          <textarea
            v-model="form.remark"
            class="remark-input"
            placeholder="请输入备注信息"
            :maxlength="500"
            auto-height
          ></textarea>
        </view>
      </view>

      <!-- 提交 -->
      <view class="submit-bar">
        <view class="submit-btn" :class="{ disabled: !canSubmit || submitting }" @tap="handleSubmit">
          <text>{{ submitting ? '提交中...' : (isEdit ? '保存修改' : '提交填报') }}</text>
        </view>
      </view>

      <view class="bottom-spacer"></view>
    </scroll-view>
  </view>
</template>

<script setup>
import { ref, computed, reactive, onMounted } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { useUserStore } from '@/stores/user'
import { submitSalesReport, updateSalesReport } from '../api/salesReport'

const userStore = useUserStore()

var scrollHeight = ref(500)
var submitting = ref(false)
var isEdit = ref(false)
var editId = ref(null)

var form = reactive({
  merchantId: '',
  merchantName: '',
  contractId: '',
  contractNo: '',
  reportDate: '',
  salesAmount: '',
  remark: ''
})

// 是否显示商户选择
var showMerchantSelect = computed(function() {
  return userStore.isMerchant && userStore.merchantCount > 1
})

// 是否显示合同选择
var showContractSelect = computed(function() {
  if (!userStore.isMerchant) return false
  const merchant = userStore.currentMerchant
  return merchant && merchant.contracts && merchant.contracts.length > 1
})

var canSubmit = computed(function() {
  // 商户身份需要选择商户和合同
  if (userStore.isMerchant) {
    return form.merchantId && form.contractId && form.reportDate && form.salesAmount && Number(form.salesAmount) > 0
  }
  return form.reportDate && form.salesAmount && Number(form.salesAmount) > 0
})

onLoad(function(options) {
  if (options.id) {
    isEdit.value = true
    editId.value = options.id
    form.reportDate = options.reportDate || ''
    form.salesAmount = options.salesAmount || ''
    form.remark = decodeURIComponent(options.remark || '')
  } else {
    // 默认今天
    var d = new Date()
    var year = d.getFullYear()
    var month = String(d.getMonth() + 1).padStart(2, '0')
    var day = String(d.getDate()).padStart(2, '0')
    form.reportDate = year + '-' + month + '-' + day
  }
})

onMounted(function() {
  var sysInfo = uni.getSystemInfoSync()
  scrollHeight.value = sysInfo.windowHeight

  // 商户身份：自动填充商户和合同信息
  if (userStore.isMerchant) {
    initMerchantInfo()
  }
})

// 初始化商户信息
function initMerchantInfo() {
  const merchant = userStore.currentMerchant
  const contract = userStore.currentContract
  if (merchant) {
    form.merchantId = merchant.merchantId
    form.merchantName = merchant.merchantName
  }
  if (contract) {
    form.contractId = contract.contractId
    form.contractNo = contract.contractNo
  }
}

// 显示商户选择器
function showMerchantPicker() {
  const list = userStore.merchantList.map(function(m) {
    return m.merchantName
  })
  uni.showActionSheet({
    itemList: list,
    success: function(res) {
      const merchant = userStore.merchantList[res.tapIndex]
      userStore.switchMerchant(merchant)
      // 更新表单
      form.merchantId = merchant.merchantId
      form.merchantName = merchant.merchantName
      // 自动选择第一个合同
      if (merchant.contracts && merchant.contracts.length > 0) {
        const contract = merchant.contracts[0]
        form.contractId = contract.contractId
        form.contractNo = contract.contractNo
      } else {
        form.contractId = ''
        form.contractNo = ''
      }
    }
  })
}

// 显示合同选择器
function showContractPicker() {
  const merchant = userStore.currentMerchant
  if (!merchant || !merchant.contracts) return
  const list = merchant.contracts.map(function(c) {
    let label = c.contractNo
    if (c.shops) {
      label += ' - ' + c.shops
    }
    return label
  })
  uni.showActionSheet({
    itemList: list,
    success: function(res) {
      const contract = merchant.contracts[res.tapIndex]
      userStore.switchContract(contract)
      form.contractId = contract.contractId
      form.contractNo = contract.contractNo
    }
  })
}

function onDateChange(e) {
  form.reportDate = e.detail.value
}

async function handleSubmit() {
  if (!canSubmit.value || submitting.value) return

  submitting.value = true
  try {
    // 构建提交数据
    var submitData = {
      reportDate: form.reportDate,
      salesAmount: form.salesAmount,
      remark: form.remark
    }
    // 商户身份附加商户和合同信息
    if (userStore.isMerchant) {
      submitData.merchantId = form.merchantId
      submitData.contractId = form.contractId
    }
    if (isEdit.value) {
      await updateSalesReport(editId.value, {
        salesAmount: form.salesAmount,
        remark: form.remark
      })
      uni.showToast({ title: '修改成功', icon: 'success' })
    } else {
      await submitSalesReport(submitData)
      uni.showToast({ title: '提交成功', icon: 'success' })
    }
    setTimeout(function() {
      uni.navigateBack()
    }, 1500)
  } catch (e) {
    uni.showToast({ title: e.message || '提交失败', icon: 'none' })
  } finally {
    submitting.value = false
  }
}
</script>

<style lang="scss" scoped>
.form-page {
  min-height: 100vh;
  background: $bg-page;
}

/* Section card */
.section-card {
  background: $bg-card; border-radius: $radius-md;
  margin: 16rpx 32rpx; padding: 28rpx; box-shadow: $shadow-card;
}
.section-header { margin-bottom: 24rpx; }
.section-title { font-size: 30rpx; font-weight: 600; color: $text-primary; }

/* Form items */
.form-item {
  margin-bottom: 28rpx;
  &:last-child { margin-bottom: 0; }
}
.form-label {
  display: block; font-size: 26rpx; font-weight: 500; color: $text-primary; margin-bottom: 12rpx;
}
.optional { color: $text-muted; font-weight: 400; }

.form-picker {
  display: flex; align-items: center; justify-content: space-between;
  padding: 16rpx 20rpx; background: $bg-page; border-radius: 8rpx;
  font-size: 28rpx; color: $text-primary;
}
.placeholder { color: $text-muted; }
.picker-arrow { font-size: 28rpx; color: $text-muted; }

.form-value-static {
  padding: 16rpx 20rpx; background: $bg-page; border-radius: 8rpx;
  font-size: 28rpx; color: $text-secondary;
}

/* Amount input */
.amount-input-wrap {
  display: flex; align-items: center;
  background: $bg-page; border-radius: 8rpx; padding: 0 20rpx;
  border: 2rpx solid $border-color;
}
.amount-prefix { font-size: 32rpx; font-weight: 600; color: $text-primary; margin-right: 8rpx; }
.amount-input { flex: 1; height: 80rpx; font-size: 32rpx; font-weight: 500; }

/* Remark */
.remark-input {
  width: 100%; min-height: 120rpx; font-size: 26rpx; color: $text-primary;
  padding: 16rpx; box-sizing: border-box; background: $bg-page; border-radius: 8rpx;
}

/* Submit */
.submit-bar { padding: 24rpx 32rpx; }
.submit-btn {
  text-align: center; padding: 24rpx; border-radius: $radius-md;
  background: $brand-primary; color: #fff; font-size: 30rpx; font-weight: 600;
  &:active { opacity: 0.85; }
  &.disabled { opacity: 0.5; }
}

.bottom-spacer { height: 32rpx; }
</style>
