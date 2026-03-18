<template>
  <view class="invoice-edit-page">
    <view class="form-container">
      <!-- 抬头类型 -->
      <view class="form-item">
        <text class="label required">抬头类型</text>
        <view class="radio-group">
          <view
            class="radio-item"
            :class="{ active: form.titleType === 1 }"
            @click="form.titleType = 1"
          >
            <text>企业</text>
          </view>
          <view
            class="radio-item"
            :class="{ active: form.titleType === 2 }"
            @click="form.titleType = 2"
          >
            <text>个人</text>
          </view>
        </view>
      </view>

      <!-- 开票抬头 -->
      <view class="form-item">
        <text class="label required">开票抬头</text>
        <input
          class="input"
          v-model="form.titleName"
          placeholder="请输入开票抬头名称"
        />
      </view>

      <!-- 税号（企业必填） -->
      <view class="form-item" v-if="form.titleType === 1">
        <text class="label required">税号</text>
        <input
          class="input"
          v-model="form.taxNo"
          placeholder="请输入纳税人识别号"
        />
      </view>

      <!-- 开户银行（企业） -->
      <view class="form-item" v-if="form.titleType === 1">
        <text class="label">开户银行</text>
        <input
          class="input"
          v-model="form.bankName"
          placeholder="请输入开户银行（选填）"
        />
      </view>

      <!-- 银行账号（企业） -->
      <view class="form-item" v-if="form.titleType === 1">
        <text class="label">银行账号</text>
        <input
          class="input"
          v-model="form.bankAccount"
          placeholder="请输入银行账号（选填）"
        />
      </view>

      <!-- 注册地址（企业） -->
      <view class="form-item" v-if="form.titleType === 1">
        <text class="label">注册地址</text>
        <input
          class="input"
          v-model="form.address"
          placeholder="请输入注册地址（选填）"
        />
      </view>

      <!-- 联系电话 -->
      <view class="form-item">
        <text class="label">联系电话</text>
        <input
          class="input"
          v-model="form.phone"
          type="tel"
          placeholder="请输入联系电话"
        />
      </view>

      <!-- 接收邮箱 -->
      <view class="form-item">
        <text class="label required">接收邮箱</text>
        <input
          class="input"
          v-model="form.email"
          type="email"
          placeholder="请输入接收发票的邮箱"
        />
      </view>

      <!-- 备注 -->
      <view class="form-item">
        <text class="label">备注</text>
        <textarea
          class="textarea"
          v-model="form.remark"
          placeholder="备注信息（选填）"
          :maxlength="200"
        />
      </view>
    </view>

    <!-- 底部按钮 -->
    <view class="bottom-bar">
      <button class="submit-btn" @click="handleSubmit" :loading="submitting">
        {{ isEdit ? '保存修改' : '保存' }}
      </button>
    </view>
  </view>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import request from '@/utils/request'

const isEdit = ref(false)
const infoId = ref(null)
const submitting = ref(false)

const form = reactive({
  titleType: 1,
  titleName: '',
  taxNo: '',
  bankName: '',
  bankAccount: '',
  address: '',
  phone: '',
  email: '',
  remark: ''
})

// 加载详情
const loadDetail = async (id) => {
  try {
    uni.showLoading({ title: '加载中...' })
    const res = await request({
      url: `/merchant/invoice-info/${id}`,
      method: 'get'
    })
    uni.hideLoading()
    if (res.code === 200 && res.data) {
      Object.assign(form, res.data)
    }
  } catch (e) {
    uni.hideLoading()
    uni.showToast({ title: '加载失败', icon: 'none' })
  }
}

// 表单校验
const validate = () => {
  if (!form.titleName) {
    uni.showToast({ title: '请输入开票抬头', icon: 'none' })
    return false
  }
  if (form.titleType === 1 && !form.taxNo) {
    uni.showToast({ title: '企业开票必须填写税号', icon: 'none' })
    return false
  }
  if (!form.email) {
    uni.showToast({ title: '请输入接收邮箱', icon: 'none' })
    return false
  }
  // 简单邮箱格式校验
  const emailReg = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
  if (!emailReg.test(form.email)) {
    uni.showToast({ title: '请输入正确的邮箱格式', icon: 'none' })
    return false
  }
  return true
}

// 提交
const handleSubmit = async () => {
  if (!validate()) return

  submitting.value = true
  try {
    const url = isEdit.value
      ? '/merchant/invoice-info/update'
      : '/merchant/invoice-info/add'

    const data = { ...form }
    if (isEdit.value) {
      data.id = infoId.value
    }

    const res = await request({
      url,
      method: 'post',
      data
    })

    if (res.code === 200) {
      uni.showToast({ title: '保存成功', icon: 'success' })
      setTimeout(() => {
        uni.navigateBack()
      }, 1500)
    } else {
      uni.showToast({ title: res.message || '保存失败', icon: 'none' })
    }
  } catch (e) {
    uni.showToast({ title: '保存失败', icon: 'none' })
  } finally {
    submitting.value = false
  }
}

onLoad((options) => {
  if (options.id) {
    infoId.value = options.id
    isEdit.value = true
    uni.setNavigationBarTitle({ title: '编辑开票信息' })
    loadDetail(options.id)
  } else {
    uni.setNavigationBarTitle({ title: '新增开票信息' })
  }
})
</script>

<style lang="scss" scoped>
.invoice-edit-page {
  min-height: 100vh;
  background-color: #f5f5f5;
  padding-bottom: 120rpx;
}

.form-container {
  background-color: #fff;
  margin: 20rpx;
  border-radius: 16rpx;
  padding: 20rpx;
}

.form-item {
  padding: 24rpx 0;
  border-bottom: 1rpx solid #f0f0f0;

  &:last-child {
    border-bottom: none;
  }

  .label {
    display: block;
    font-size: 28rpx;
    color: #333;
    margin-bottom: 16rpx;

    &.required::before {
      content: '*';
      color: #ff4d4f;
      margin-right: 8rpx;
    }
  }

  .input {
    width: 100%;
    height: 80rpx;
    background-color: #f5f5f5;
    border-radius: 12rpx;
    padding: 0 24rpx;
    font-size: 28rpx;
  }

  .textarea {
    width: 100%;
    height: 160rpx;
    background-color: #f5f5f5;
    border-radius: 12rpx;
    padding: 20rpx 24rpx;
    font-size: 28rpx;
  }
}

.radio-group {
  display: flex;
  gap: 24rpx;

  .radio-item {
    flex: 1;
    height: 80rpx;
    display: flex;
    align-items: center;
    justify-content: center;
    background-color: #f5f5f5;
    border-radius: 12rpx;
    font-size: 28rpx;
    color: #666;
    border: 2rpx solid transparent;

    &.active {
      background-color: #e6f7ff;
      color: #1890ff;
      border-color: #1890ff;
    }
  }
}

.bottom-bar {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  padding: 20rpx 30rpx;
  background-color: #fff;
  box-shadow: 0 -2rpx 10rpx rgba(0,0,0,0.05);

  .submit-btn {
    width: 100%;
    height: 88rpx;
    background-color: #1890ff;
    color: #fff;
    border: none;
    border-radius: 50rpx;
    font-size: 30rpx;
  }
}
</style>
