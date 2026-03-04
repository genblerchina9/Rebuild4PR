<template>
  <view class="kpi-card">
    <text class="kpi-value">{{ value }}</text>
    <text class="kpi-label">{{ label }}</text>
    <text class="kpi-trend">{{ trend || ' ' }}</text>
  </view>
</template>

<script setup>
defineProps({
  value: {
    type: [String, Number],
    default: '--'
  },
  label: {
    type: String,
    default: ''
  },
  trend: {
    type: String,
    default: ''
  }
})
</script>

<style lang="scss" scoped>
.kpi-card {
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  background: rgba(255, 255, 255, 0.15);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  border: 1px solid rgba(255, 255, 255, 0.25);
  border-radius: 24rpx;
  padding: 20rpx 24rpx;
  height: 140rpx;
  box-sizing: border-box;
  overflow: hidden;
}

.kpi-value {
  font-size: 44rpx;
  font-weight: bold;
  color: #FFFFFF;
  line-height: 1.2;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.kpi-label {
  font-size: 22rpx;
  color: rgba(255, 255, 255, 0.85);
  line-height: 1.3;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.kpi-trend {
  font-size: 20rpx;
  color: rgba(255, 255, 255, 0.6);
  line-height: 1.3;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  min-height: 26rpx;
}
</style>
