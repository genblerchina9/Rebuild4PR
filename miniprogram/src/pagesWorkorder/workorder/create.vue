<template>
  <view class="create-page">
    <!-- 表单内容 -->
    <scroll-view scroll-y class="form-scroll">
      <view class="form-spacer"></view>

      <!-- 工单标题 -->
      <view class="form-group">
        <text class="form-label">工单标题 <text class="required">*</text></text>
        <input
          class="form-input"
          v-model="form.title"
          placeholder="请简要描述问题"
          maxlength="100"
        />
      </view>

      <!-- 工单类型 -->
      <view class="form-group">
        <text class="form-label">工单类型 <text class="required">*</text></text>
        <view class="type-selector">
          <view
            v-for="t in typeOptions"
            :key="t.value"
            class="type-item"
            :class="{ active: form.orderType === t.value }"
            @tap="form.orderType = t.value"
          >
            <text>{{ t.icon }} {{ t.label }}</text>
          </view>
        </view>
      </view>

      <!-- 优先级 -->
      <view class="form-group">
        <text class="form-label">优先级 <text class="required">*</text></text>
        <view class="type-selector">
          <view
            v-for="p in priorityOptions"
            :key="p.value"
            class="type-item"
            :class="{ active: form.priority === p.value, ['priority-' + p.value]: true }"
            @tap="form.priority = p.value"
          >
            <text>{{ p.icon }} {{ p.label }}</text>
          </view>
        </view>
      </view>

      <!-- 位置 -->
      <view class="form-group">
        <text class="form-label">位置</text>
        <input
          class="form-input"
          v-model="form.locationDesc"
          placeholder="如：A栋 3楼 301室"
        />
      </view>

      <!-- 问题描述 -->
      <view class="form-group">
        <text class="form-label">问题描述</text>
        <textarea
          class="form-textarea"
          v-model="form.description"
          placeholder="请详细描述问题情况..."
          maxlength="500"
          :auto-height="false"
        />
      </view>

      <!-- 现场照片 -->
      <view class="form-group">
        <text class="form-label">现场照片</text>
      </view>
      <view class="photo-grid">
        <view
          v-for="(img, idx) in imageList"
          :key="idx"
          class="photo-item"
        >
          <image :src="img.tempPath" mode="aspectFill" class="photo-img" />
          <view class="photo-remove" @tap.stop="removeImage(idx)">
            <text>×</text>
          </view>
        </view>
        <view
          v-if="imageList.length < 9"
          class="photo-item photo-add"
          @tap="chooseImage"
        >
          <text class="photo-add-icon">📷</text>
          <text class="photo-add-text">拍照/相册</text>
        </view>
      </view>

      <view class="form-bottom-spacer"></view>
    </scroll-view>

    <!-- 底部提交 -->
    <view class="bottom-actions">
      <view class="submit-btn" :class="{ disabled: submitting }" @tap="handleSubmit">
        <text>{{ submitting ? '提交中...' : '提交工单' }}</text>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref, reactive, computed } from 'vue'
import { createOrder } from '@/api/workOrder'
import { uploadFile } from '../api/file'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const submitting = ref(false)
const imageList = ref([])

// 获取当前商户和铺位信息
const currentMerchantInfo = computed(() => {
  const merchant = userStore.currentMerchant
  const contract = userStore.currentContract

  return {
    merchantId: merchant ? merchant.merchantId : null,
    merchantName: merchant ? merchant.merchantName : '',
    shopId: contract ? contract.assetId : null
  }
})

const form = reactive({
  title: '',
  orderType: 'REPAIR',
  priority: 'NORMAL',
  locationDesc: '',
  description: ''
})

const typeOptions = [
  { value: 'REPAIR', label: '报修', icon: '🔧' },
  { value: 'INSPECTION', label: '巡检', icon: '🔍' },
  { value: 'OTHER', label: '其他', icon: '📦' }
]

const priorityOptions = [
  { value: 'HIGH', label: '紧急', icon: '🔴' },
  { value: 'NORMAL', label: '一般', icon: '🟡' },
  { value: 'LOW', label: '低', icon: '🟢' }
]

function chooseImage() {
  uni.chooseImage({
    count: 9 - imageList.value.length,
    sizeType: ['compressed'],
    sourceType: ['album', 'camera'],
    success: (res) => {
      const newImages = res.tempFilePaths.map(path => ({
        tempPath: path,
        url: '' // 上传后的URL
      }))
      imageList.value.push(...newImages)
    }
  })
}

function removeImage(idx) {
  imageList.value.splice(idx, 1)
}

async function handleSubmit() {
  if (!form.title.trim()) {
    uni.showToast({ title: '请输入工单标题', icon: 'none' })
    return
  }
  if (submitting.value) return
  submitting.value = true

  try {
    // 1. 上传图片
    const uploadedUrls = []
    for (const img of imageList.value) {
      if (!img.url) {
        const result = await uploadFile(img.tempPath)
        img.url = result.url || result
        uploadedUrls.push(img.url)
      } else {
        uploadedUrls.push(img.url)
      }
    }

    // 2. 提交工单
    const orderData = {
      title: form.title.trim(),
      orderType: form.orderType,
      priority: form.priority,
      locationDesc: form.locationDesc,
      description: form.description,
      images: uploadedUrls
    }

    // 添加商户和铺位信息（商户角色才传递）
    if (userStore.isMerchant && currentMerchantInfo.value && currentMerchantInfo.value.merchantId) {
      orderData.merchantId = currentMerchantInfo.value.merchantId
      if (currentMerchantInfo.value.shopId) {
        orderData.shopId = currentMerchantInfo.value.shopId
      }
    }

    await createOrder(orderData)

    uni.showToast({ title: '提交成功', icon: 'success' })
    setTimeout(() => {
      uni.navigateBack()
    }, 1200)
  } catch (e) {
    uni.showToast({ title: '提交失败，请重试', icon: 'none' })
  } finally {
    submitting.value = false
  }
}

</script>

<style lang="scss" scoped>
.create-page {
  min-height: 100vh;
  background-color: $bg-page;
  display: flex;
  flex-direction: column;
}

// 表单
.form-scroll {
  flex: 1;
}

.form-spacer {
  height: 24rpx;
}

.form-bottom-spacer {
  height: 200rpx;
}

.form-group {
  padding: 0 32rpx;
  margin-bottom: 32rpx;
}

.form-label {
  display: block;
  font-size: 28rpx;
  font-weight: 500;
  color: $text-primary;
  margin-bottom: 12rpx;
}

.required {
  color: $color-danger;
}

.form-input {
  width: 100%;
  height: 88rpx;
  border: 2rpx solid $border-color;
  border-radius: $radius-sm;
  padding: 0 28rpx;
  font-size: 28rpx;
  color: $text-primary;
  background: $bg-card;
}

.form-textarea {
  width: 100%;
  height: 200rpx;
  border: 2rpx solid $border-color;
  border-radius: $radius-sm;
  padding: 24rpx 28rpx;
  font-size: 28rpx;
  color: $text-primary;
  background: $bg-card;
}

// 类型/优先级选择器
.type-selector {
  display: flex;
  gap: 16rpx;
}

.type-item {
  flex: 1;
  text-align: center;
  padding: 16rpx 0;
  border-radius: 40rpx;
  font-size: 26rpx;
  font-weight: 500;
  color: $text-secondary;
  background: $bg-card;
  border: 2rpx solid $border-color;

  &.active {
    background: $brand-primary;
    color: #fff;
    border-color: $brand-primary;
  }

  &.priority-high.active {
    background: $color-danger;
    border-color: $color-danger;
  }

  &.priority-low.active {
    background: $color-success;
    border-color: $color-success;
  }
}

// 照片上传
.photo-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 16rpx;
  padding: 0 32rpx;
}

.photo-item {
  width: 210rpx;
  height: 210rpx;
  border-radius: $radius-sm;
  overflow: hidden;
  position: relative;
}

.photo-img {
  width: 100%;
  height: 100%;
}

.photo-remove {
  position: absolute;
  top: 4rpx;
  right: 4rpx;
  width: 40rpx;
  height: 40rpx;
  background: rgba(0, 0, 0, 0.5);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 28rpx;
}

.photo-add {
  border: 4rpx dashed $border-color;
  background: #FAFBFF;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8rpx;
}

.photo-add-icon {
  font-size: 56rpx;
  color: $text-muted;
}

.photo-add-text {
  font-size: 24rpx;
  color: $text-muted;
}

// 底部操作
.bottom-actions {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  background: $bg-card;
  padding: 24rpx 32rpx;
  padding-bottom: calc(24rpx + env(safe-area-inset-bottom));
  box-shadow: 0 -4rpx 24rpx rgba(0, 0, 0, 0.06);
  z-index: 49;
}

.submit-btn {
  width: 100%;
  height: 88rpx;
  background: $brand-primary;
  border-radius: $radius-sm;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 30rpx;
  font-weight: 600;

  &:active {
    opacity: 0.85;
  }

  &.disabled {
    opacity: 0.6;
  }
}
</style>
