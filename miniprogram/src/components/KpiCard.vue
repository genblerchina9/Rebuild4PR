<template>
  <view class="kpi-card" :class="[`kpi-card--${color}`]">
    <text class="kpi-value" :class="[`kpi-value--${color}`]">{{ value }}</text>
    <text class="kpi-label">{{ label }}</text>
    <text v-if="trend" class="kpi-trend" :class="[`kpi-trend--${color}`]">{{ trend }}</text>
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
  },
  color: {
    type: String,
    default: 'blue',
    validator: v => ['blue', 'red', 'dark', 'green'].includes(v)
  }
})
</script>

<style lang="scss" scoped>
.kpi-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: flex-start;
  padding-top: 38rpx;
  background: rgba(255, 255, 255, 0.9);
  backdrop-filter: blur(20rpx);
  -webkit-backdrop-filter: blur(20rpx);
  border-radius: 32rpx;
  height: 200rpx;
  width: 100%;
  box-sizing: border-box;
  border: 2rpx solid rgba(255, 255, 255, 0.5);
  box-shadow: 0 2rpx 6rpx 0 rgba(0, 0, 0, 0.1), 0 2rpx 4rpx 0 rgba(0, 0, 0, 0.1);
  overflow: hidden;
}

.kpi-value {
  font-size: 48rpx;
  font-weight: 700;
  line-height: 64rpx;
  height: 64rpx;
  text-align: center;
  font-family: 'Inter', sans-serif;

  &--blue { color: #155DFC; }
  &--red { color: #FB2C36; }
  &--dark { color: #1D293D; }
  &--green { color: #00BC7D; }
}

.kpi-label {
  font-size: 24rpx;
  color: #62748E;
  line-height: 32rpx;
  height: 32rpx;
  text-align: center;
  font-family: 'Inter', 'Noto Sans SC', sans-serif;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 100%;
  padding: 0 8rpx;
}

.kpi-trend {
  font-size: 20rpx;
  line-height: 24rpx;
  height: 24rpx;
  text-align: center;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 100%;
  padding: 0 8rpx;

  &--blue { color: #155DFC; }
  &--red { color: #FB2C36; }
  &--dark { color: #62748E; }
  &--green { color: #00BC7D; }
}
</style>
