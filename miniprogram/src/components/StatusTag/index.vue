<template>
  <view class="status-tag" :class="[`status-tag--${type}`]">
    <slot></slot>
  </view>
</template>

<script setup>
defineProps({
  type: {
    type: String,
    default: 'default',
    validator: v => ['default', 'pending', 'processing', 'done', 'urgent'].includes(v)
  }
})
</script>

<style lang="scss" scoped>
.status-tag {
  display: inline-flex;
  align-items: center;
  padding: 4rpx 16rpx;
  border-radius: 20rpx;
  font-size: 22rpx;
  font-weight: 500;

  &--default {
    background: rgba(116, 141, 166, 0.15);
    color: #748DA6;
  }

  &--pending {
    background: rgba(255, 184, 0, 0.15);
    color: #CC9400;
  }

  &--processing {
    background: rgba(43, 90, 237, 0.15);
    color: $brand-primary;
  }

  &--done {
    background: rgba(0, 196, 140, 0.15);
    color: $color-success;
  }

  &--urgent {
    background: rgba(255, 71, 87, 0.15);
    color: $color-danger;
  }
}
</style>
