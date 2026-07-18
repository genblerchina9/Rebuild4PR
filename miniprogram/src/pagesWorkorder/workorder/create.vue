<template>
  <view class="create-page">
    <!-- ========== 渐变标题头 ========== -->
    <view class="grad-head" :style="{ paddingTop: (statusBarPx + 12) + 'px' }">
      <view class="decor"></view>
      <view class="head-back" @tap="goBack">
        <AppIcon name="arrowLeft" color="#FFFFFF" :size="40" />
      </view>
      <view class="g-title">创建工单</view>
      <view class="g-sub">填写工单信息，提交后工作人员将尽快处理</view>
    </view>

    <scroll-view scroll-y class="form-scroll">
      <!-- ========== 基本信息 ========== -->
      <view class="card">
        <view class="card-title">基本信息</view>
        <view class="form-item">
          <text class="form-label">工单标题 <text class="req">*</text></text>
          <input
            class="form-input"
            v-model="form.title"
            placeholder="请简要描述问题"
            placeholder-class="ph"
            maxlength="100"
          />
        </view>
        <view class="form-item">
          <text class="form-label">位置</text>
          <input
            class="form-input"
            v-model="form.locationDesc"
            placeholder="如：A栋 3楼 301室"
            placeholder-class="ph"
          />
        </view>
        <view class="form-item">
          <text class="form-label">工单类型 <text class="req">*</text></text>
          <view class="grid3">
            <view
              v-for="t in typeOptions"
              :key="t.value"
              :class="['cell', { on: form.orderType === t.value }]"
              @tap="form.orderType = t.value"
            >
              <AppIcon :name="t.icon" :color="form.orderType === t.value ? '#2563EB' : '#3C3C43'" :size="40" />
              <text class="cell-text">{{ t.label }}</text>
            </view>
          </view>
        </view>
        <view class="form-item">
          <text class="form-label">优先级 <text class="req">*</text></text>
          <view class="grid3">
            <view
              v-for="p in priorityOptions"
              :key="p.value"
              :class="['cell', { on: form.priority === p.value }]"
              @tap="form.priority = p.value"
            >
              <AppIcon :name="p.icon" :color="p.iconColor" :size="40" />
              <text class="cell-text">{{ p.label }}</text>
            </view>
          </view>
        </view>
      </view>

      <!-- ========== 详情描述 ========== -->
      <view class="card">
        <view class="card-title">详情描述</view>
        <view class="form-item">
          <text class="form-label">问题描述</text>
          <textarea
            class="form-textarea"
            v-model="form.description"
            placeholder="请详细描述问题情况..."
            placeholder-class="ph"
            maxlength="500"
            :auto-height="false"
          />
        </view>
        <view class="form-item">
          <text class="form-label">现场照片</text>
          <view class="photo-grid">
            <view
              v-for="(img, idx) in imageList"
              :key="idx"
              class="photo-item"
            >
              <image :src="img.tempPath" mode="aspectFill" class="photo-img" />
              <view class="photo-remove" @tap.stop="removeImage(idx)">
                <AppIcon name="close" color="#FFFFFF" :size="28" />
              </view>
            </view>
            <view
              v-if="imageList.length < 9"
              class="photo-add"
              @tap="chooseImage"
            >
              <AppIcon name="plus" color="#9AA3B2" :size="56" />
              <text class="photo-add-text">上传</text>
            </view>
          </view>
        </view>
      </view>

      <view class="bottom-spacer"></view>
    </scroll-view>

    <!-- ========== 底部提交 ========== -->
    <view class="bottom-bar">
      <view class="submit-btn" :class="{ disabled: submitting }" @tap="handleSubmit">
        <text>{{ submitting ? '提交中...' : '提交工单' }}</text>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { createOrder } from '@/api/workOrder'
import { uploadFile } from '../api/file'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const submitting = ref(false)
const imageList = ref([])
const statusBarPx = ref(0)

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
  { value: 'REPAIR', label: '报修', icon: 'workorderRepair' },
  { value: 'INSPECTION', label: '巡检', icon: 'workorderInspect' },
  { value: 'OTHER', label: '其他', icon: 'workorderOther' }
]

const priorityOptions = [
  { value: 'HIGH', label: '紧急', icon: 'alert-circle', iconColor: '#F5483B' },
  { value: 'NORMAL', label: '一般', icon: 'clock', iconColor: '#FA8C16' },
  { value: 'LOW', label: '低', icon: 'check', iconColor: '#33A45E' }
]

onMounted(() => {
  const sysInfo = uni.getSystemInfoSync()
  statusBarPx.value = sysInfo.statusBarHeight || 0
})

function goBack() {
  uni.navigateBack()
}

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
  background: #F4F6FB;
  display: flex;
  flex-direction: column;
}

/* ========== 渐变标题头 ========== */
.grad-head {
  position: relative;
  background: linear-gradient(160deg, #5B8DEF 0%, #3B6FE0 55%, #2F5BC9 100%);
  padding: 16rpx 36rpx 48rpx;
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

/* ========== 滚动区 ========== */
.form-scroll {
  flex: 1;
}

.bottom-spacer {
  height: 200rpx;
}

/* ========== 分组卡片 ========== */
.card {
  background: #fff;
  border-radius: 32rpx;
  margin: 28rpx;
  padding: 32rpx;
  box-shadow: 0 8rpx 28rpx rgba(28,34,48,0.05);
}
.card-title {
  font-size: 30rpx;
  font-weight: 700;
  color: #1A1F36;
  margin-bottom: 24rpx;
  display: flex;
  align-items: center;
}
.card-title::before {
  content: '';
  width: 8rpx; height: 28rpx;
  background: #3B6FE0;
  border-radius: 6rpx;
  margin-right: 14rpx;
}

.form-item {
  margin-bottom: 28rpx;
}
.form-item:last-child {
  margin-bottom: 0;
}
.form-label {
  display: block;
  font-size: 26rpx;
  font-weight: 500;
  color: #5A6273;
  margin-bottom: 14rpx;
}
.req {
  color: #F5483B;
}

/* ========== 输入框 ========== */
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

.form-textarea {
  width: 100%;
  min-height: 160rpx;
  border: 1.5rpx solid #E5E8EE;
  border-radius: 12rpx;
  padding: 20rpx 24rpx;
  font-size: 28rpx;
  color: #1A1F36;
  background: #FAFBFC;
  box-sizing: border-box;
}

/* ========== 九宫格选择 ========== */
.grid3 {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16rpx;
}
.cell {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8rpx;
  padding: 24rpx 12rpx;
  border: 1.5rpx solid #E5E8EE;
  border-radius: 12rpx;
  background: #FAFBFC;
}
.cell.on {
  background: #EBF3FF;
  border-color: #3B6FE0;
}
.cell-text {
  font-size: 26rpx;
  color: #5A6273;
}
.cell.on .cell-text {
  color: #3B6FE0;
  font-weight: 600;
}

/* ========== 照片上传 ========== */
.photo-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 16rpx;
}
.photo-item {
  width: 200rpx;
  height: 200rpx;
  border-radius: 12rpx;
  overflow: hidden;
  position: relative;
}
.photo-img {
  width: 100%;
  height: 100%;
}
.photo-remove {
  position: absolute;
  top: 6rpx;
  right: 6rpx;
  width: 40rpx; height: 40rpx;
  background: rgba(0,0,0,0.5);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 28rpx;
}
.photo-add {
  width: 200rpx;
  height: 200rpx;
  border: 1.5rpx dashed #C5CBD6;
  border-radius: 12rpx;
  background: #FAFBFC;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8rpx;
}
.photo-add-text {
  font-size: 24rpx;
  color: #B8BFCC;
}

/* ========== 底部操作栏 ========== */
.bottom-bar {
  position: fixed;
  bottom: 0; left: 0; right: 0;
  background: #fff;
  padding: 20rpx 36rpx;
  padding-bottom: calc(20rpx + env(safe-area-inset-bottom));
  box-shadow: 0 -4rpx 24rpx rgba(0,0,0,0.06);
  z-index: 49;
}
.submit-btn {
  width: 100%;
  height: 92rpx;
  background: linear-gradient(135deg, #5B8DEF, #3B6FE0);
  border-radius: 14rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 30rpx;
  font-weight: 600;
  box-shadow: 0 8rpx 20rpx rgba(59,111,224,0.28);
}
.submit-btn.disabled {
  opacity: 0.6;
}
.submit-btn:active {
  opacity: 0.85;
}
</style>
