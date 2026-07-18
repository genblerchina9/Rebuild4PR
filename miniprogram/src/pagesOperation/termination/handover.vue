<template>
  <view class="handover-page">
    <scroll-view scroll-y class="handover-scroll" :style="{ height: scrollHeight + 'px' }">
      <!-- 说明 -->
      <view class="tip-card">
        <AppIcon name="shop" color="#2563EB" :size="36" />
        <view class="tip-content">
          <text class="tip-title">物品交还确认</text>
          <text class="tip-desc">请确认已将铺位内所有物品清理完毕，并拍照留存。此操作作为辅助凭证记录，不影响退场审批主流程。</text>
        </view>
      </view>

      <!-- 拍照上传 -->
      <view class="section-card">
        <view class="section-header">
          <text class="section-title">现场照片</text>
          <text class="section-sub">(最多9张)</text>
        </view>
        <view class="image-grid">
          <view v-for="(img, idx) in imageList" :key="idx" class="image-item" @tap="previewImage(idx)">
            <image :src="img" mode="aspectFill" class="image-thumb"></image>
            <view class="image-remove" @tap.stop="removeImage(idx)">
              <AppIcon name="close" color="#FFFFFF" :size="28" />
            </view>
          </view>
          <view v-if="imageList.length < 9" class="image-add" @tap="chooseImage">
            <AppIcon name="plus" color="#9AA3B2" :size="56" />
            <text class="image-add-text">添加照片</text>
          </view>
        </view>
      </view>

      <!-- 备注 -->
      <view class="section-card">
        <view class="section-header">
          <text class="section-title">备注说明</text>
        </view>
        <textarea
          v-model="remark"
          class="remark-input"
          placeholder="请输入交还说明（选填）"
          :maxlength="500"
          auto-height
        ></textarea>
      </view>

      <!-- 提交按钮 -->
      <view class="submit-bar">
        <view class="submit-btn" :class="{ disabled: submitting }" @tap="handleSubmit">
          <text>{{ submitting ? '提交中...' : '确认交还' }}</text>
        </view>
      </view>

      <view class="bottom-spacer"></view>
    </scroll-view>
  </view>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { confirmHandover } from '../api/termination'
import { BASE_URL } from '@/utils/request'
import { getToken } from '@/utils/auth'

var scrollHeight = ref(500)
var terminationId = ref(null)
var imageList = ref([])
var remark = ref('')
var submitting = ref(false)

onLoad(function(options) {
  terminationId.value = options.id
})

onMounted(function() {
  var sysInfo = uni.getSystemInfoSync()
  scrollHeight.value = sysInfo.windowHeight
})

function chooseImage() {
  var remaining = 9 - imageList.value.length
  if (remaining <= 0) return
  uni.chooseImage({
    count: remaining,
    sizeType: ['compressed'],
    sourceType: ['album', 'camera'],
    success: function(res) {
      imageList.value = imageList.value.concat(res.tempFilePaths)
    }
  })
}

function removeImage(idx) {
  imageList.value.splice(idx, 1)
}

function previewImage(idx) {
  uni.previewImage({
    current: idx,
    urls: imageList.value
  })
}

async function handleSubmit() {
  if (submitting.value) return

  uni.showModal({
    title: '确认交还',
    content: '确认已完成铺位物品清理和交还？',
    success: async function(modalRes) {
      if (!modalRes.confirm) return

      submitting.value = true
      try {
        // 上传图片（如有）
        var uploadedUrls = []
        for (var i = 0; i < imageList.value.length; i++) {
          var imgPath = imageList.value[i]
          // 如果是本地临时文件，需要上传
          if (imgPath.indexOf('tmp') >= 0 || imgPath.indexOf('temp') >= 0) {
            try {
              var uploadRes = await uploadFile(imgPath)
              uploadedUrls.push(uploadRes)
            } catch (e) {
              uploadedUrls.push(imgPath)
            }
          } else {
            uploadedUrls.push(imgPath)
          }
        }

        var data = {
          remark: remark.value
        }
        if (uploadedUrls.length > 0) {
          data.images = JSON.stringify(uploadedUrls)
        }

        await confirmHandover(terminationId.value, data)
        uni.showToast({ title: '交还确认成功', icon: 'success' })
        setTimeout(function() {
          uni.navigateBack()
        }, 1500)
      } catch (e) {
        uni.showToast({ title: e.message || '提交失败', icon: 'none' })
      } finally {
        submitting.value = false
      }
    }
  })
}

function uploadFile(filePath) {
  return new Promise(function(resolve, reject) {
    uni.uploadFile({
      url: BASE_URL + '/file/upload',
      filePath: filePath,
      name: 'file',
      header: { 'Authorization': 'Bearer ' + getToken() },
      success: function(res) {
        try {
          var data = JSON.parse(res.data)
          if (data.code === 200 && data.data) {
            resolve(data.data)
          } else {
            reject(new Error(data.message || '上传失败'))
          }
        } catch (e) {
          reject(e)
        }
      },
      fail: function(err) {
        reject(err)
      }
    })
  })
}
</script>

<style lang="scss" scoped>
.handover-page {
  min-height: 100vh;
  background: $bg-page;
}

/* Tip card */
.tip-card {
  display: flex; background: #EFF6FF; border-radius: $radius-md;
  margin: 16rpx 32rpx; padding: 24rpx; border-left: 6rpx solid $brand-primary;
}
.tip-icon { font-size: 40rpx; margin-right: 16rpx; flex-shrink: 0; }
.tip-content { flex: 1; }
.tip-title { display: block; font-size: 28rpx; font-weight: 600; color: $text-primary; margin-bottom: 4rpx; }
.tip-desc { display: block; font-size: 24rpx; color: $text-secondary; line-height: 1.5; }

/* Section card */
.section-card {
  background: $bg-card; border-radius: $radius-md;
  margin: 16rpx 32rpx; padding: 28rpx; box-shadow: $shadow-card;
}
.section-header { display: flex; align-items: baseline; margin-bottom: 20rpx; }
.section-title { font-size: 28rpx; font-weight: 600; color: $text-primary; }
.section-sub { font-size: 22rpx; color: $text-muted; margin-left: 8rpx; }

/* Image grid */
.image-grid {
  display: flex; flex-wrap: wrap; gap: 16rpx;
}
.image-item {
  position: relative; width: 180rpx; height: 180rpx; border-radius: 12rpx; overflow: hidden;
}
.image-thumb { width: 100%; height: 100%; }
.image-remove {
  position: absolute; top: 4rpx; right: 4rpx;
  width: 36rpx; height: 36rpx; border-radius: 50%;
  background: rgba(0, 0, 0, 0.5); color: #fff;
  display: flex; align-items: center; justify-content: center;
  font-size: 18rpx;
}
.image-add {
  width: 180rpx; height: 180rpx; border-radius: 12rpx;
  border: 2rpx dashed $border-color; background: $bg-page;
  display: flex; flex-direction: column; align-items: center; justify-content: center;
}
.image-add-icon { font-size: 40rpx; color: $text-muted; }
.image-add-text { font-size: 22rpx; color: $text-muted; margin-top: 8rpx; }

/* Remark input */
.remark-input {
  width: 100%; min-height: 120rpx; font-size: 26rpx; color: $text-primary;
  padding: 16rpx; box-sizing: border-box; background: $bg-page; border-radius: 8rpx;
}

/* Submit bar */
.submit-bar { padding: 24rpx 32rpx; }
.submit-btn {
  text-align: center; padding: 24rpx; border-radius: $radius-md;
  background: $brand-primary; color: #fff; font-size: 30rpx; font-weight: 600;
  &:active { opacity: 0.85; }
  &.disabled { opacity: 0.5; }
}

.bottom-spacer { height: 32rpx; }
</style>
