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
  background-color: rgba(37, 99, 235, 0.1);
  .status-tag__text { color: #2563EB; }
}

.status-tag--success {
  background-color: rgba(16, 185, 129, 0.1);
  .status-tag__text { color: #10B981; }
}

.status-tag--warning {
  background-color: rgba(245, 158, 11, 0.1);
  .status-tag__text { color: #F59E0B; }
}

.status-tag--danger {
  background-color: rgba(239, 68, 68, 0.1);
  .status-tag__text { color: #EF4444; }
}

.status-tag--info {
  background-color: rgba(100, 116, 139, 0.1);
  .status-tag__text { color: #64748B; }
}
</style>
