<template>
  <view :class="['status-tag', 'status-tag--' + type]">
    <text class="status-tag__text">{{ text }}</text>
  </view>
</template>

<script setup>
defineProps({
  type: {
    type: String,
    default: 'info',
    validator: (v) => ['primary', 'success', 'warning', 'danger', 'info'].includes(v)
  },
  text: {
    type: String,
    default: ''
  }
})
</script>

<style lang="scss" scoped>
.status-tag {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  padding: 4rpx 16rpx;
  border-radius: 8rpx;
  line-height: 1.5;
}

.status-tag__text {
  font-size: 22rpx;
  white-space: nowrap;
}

.status-tag--primary {
  background-color: rgba(43, 90, 237, 0.1);
  .status-tag__text { color: #2B5AED; }
}

.status-tag--success {
  background-color: rgba(0, 196, 140, 0.1);
  .status-tag__text { color: #00C48C; }
}

.status-tag--warning {
  background-color: rgba(255, 184, 0, 0.1);
  .status-tag__text { color: #E6A600; }
}

.status-tag--danger {
  background-color: rgba(255, 71, 87, 0.1);
  .status-tag__text { color: #FF4757; }
}

.status-tag--info {
  background-color: rgba(116, 141, 166, 0.1);
  .status-tag__text { color: #748DA6; }
}
</style>
