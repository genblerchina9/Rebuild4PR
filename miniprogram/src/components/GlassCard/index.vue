<template>
  <view class="glass-card" :class="{ 'glass-card--small': small }">
    <slot></slot>
  </view>
</template>

<script setup>
defineProps({
  small: { type: Boolean, default: false }
})
</script>

<style lang="scss" scoped>
.glass-card {
  background: rgba(255, 255, 255, 0.7);
  backdrop-filter: blur(20rpx);
  -webkit-backdrop-filter: blur(20rpx);
  border-radius: $radius-lg;
  padding: 24rpx;
  border: 1rpx solid rgba(255, 255, 255, 0.5);
  box-shadow: $shadow-card;

  &--small {
    padding: 16rpx;
    border-radius: $radius-sm;
  }
}
</style>
