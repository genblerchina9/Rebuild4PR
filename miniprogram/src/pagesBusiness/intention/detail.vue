<template>
  <view class="page-container">
    <view class="placeholder">
      <text class="placeholder-text">意向详情</text>
      <text class="placeholder-desc">功能开发中...</text>
    </view>
  </view>
</template>

<script setup>
</script>

<style lang="scss" scoped>
.page-container {
  min-height: 100vh;
  background-color: #F5F6FA;
  display: flex;
  align-items: center;
  justify-content: center;
}

.placeholder {
  text-align: center;
}

.placeholder-text {
  display: block;
  font-size: 36rpx;
  font-weight: 600;
  color: #1A1A2E;
  margin-bottom: 16rpx;
}

.placeholder-desc {
  display: block;
  font-size: 28rpx;
  color: #8E8EA0;
}
</style>
