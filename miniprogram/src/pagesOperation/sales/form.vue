<template>
  <view class="form-page">
    <scroll-view scroll-y class="form-scroll" :style="{ height: scrollHeight + 'px' }">
      <!-- 表单 -->
      <view class="section-card">
        <view class="section-header">
          <text class="section-title">{{ isEdit ? '修改销售数据' : '填报今日销售' }}</text>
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
import { submitSalesReport, updateSalesReport } from '../api/salesReport'

var scrollHeight = ref(500)
var submitting = ref(false)
var isEdit = ref(false)
var editId = ref(null)

var form = reactive({
  reportDate: '',
  salesAmount: '',
  remark: ''
})

var canSubmit = computed(function() {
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
})

function onDateChange(e) {
  form.reportDate = e.detail.value
}

async function handleSubmit() {
  if (!canSubmit.value || submitting.value) return

  submitting.value = true
  try {
    if (isEdit.value) {
      await updateSalesReport(editId.value, {
        salesAmount: form.salesAmount,
        remark: form.remark
      })
      uni.showToast({ title: '修改成功', icon: 'success' })
    } else {
      await submitSalesReport({
        reportDate: form.reportDate,
        salesAmount: form.salesAmount,
        remark: form.remark
      })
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
