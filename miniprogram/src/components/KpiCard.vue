<template>
  <view class="kpi-card" :class="[`kpi-card--${color}`]">
    <text class="kpi-value" :class="[`kpi-value--${color}`]">{{ value }}</text>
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
  },
  color: {
    type: String,
    default: 'default',
    validator: v => ['default', 'blue', 'orange', 'green', 'red'].includes(v)
  }
})
</script>

<style lang="scss" scoped>
.kpi-card {
  display: flex;
  flex-direction: column;
  justify-content: center;
  background: rgba(255, 255, 255, 0.85);
  backdrop-filter: blur(20rpx);
  -webkit-backdrop-filter: blur(20rpx);
  border-radius: 16rpx;
  padding: 20rpx 16rpx;
  height: 220rpx; // 接近正方形
  box-sizing: border-box;
  border: 1rpx solid rgba(255, 255, 255, 0.5);

  &--blue {
    .kpi-value--blue { color: $brand-primary; }
  }
  &--orange {
    .kpi-value--orange { color: $color-accent; }
  }
  &--green {
    .kpi-value--green { color: $color-success; }
  }
  &--red {
    .kpi-value--red { color: $color-danger; }
  }
}

.kpi-value {
  font-size: 48rpx; // 24px
  font-weight: 700;
  color: $text-primary;
  line-height: 1.2;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;

  &--blue { color: $brand-primary; }
  &--orange { color: $color-accent; }
  &--green { color: $color-success; }
  &--red { color: $color-danger; }
}

.kpi-label {
  font-size: 24rpx; // 12px
  color: $text-secondary;
  line-height: 1.3;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  margin-top: 8rpx;
}

.kpi-trend {
  font-size: 22rpx; // 11px
  color: $text-muted;
  line-height: 1.3;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  margin-top: 4rpx;
}
</style>
