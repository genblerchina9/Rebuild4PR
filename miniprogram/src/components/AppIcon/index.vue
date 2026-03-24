<template>
  <view class="icon-box" :style="boxStyle">
    <!-- 加号图标 -->
    <view v-if="name === 'add'" class="icon-plus">
      <view class="plus-h"></view>
      <view class="plus-v"></view>
    </view>
    <!-- 对勾图标 -->
    <view v-else-if="name === 'approval'" class="icon-check">
      <view class="check-right"></view>
      <view class="check-bottom"></view>
    </view>
    <!-- 用户图标 -->
    <view v-else-if="name === 'intention' || name === 'message'" class="icon-user">
      <view class="user-head"></view>
      <view class="user-body"></view>
    </view>
    <!-- 合同/文档图标 -->
    <view v-else-if="name === 'contract' || name === 'workorder'" class="icon-doc">
      <view class="doc-line" style="width:60%"></view>
      <view class="doc-line" style="width:80%"></view>
      <view class="doc-line" style="width:50%"></view>
    </view>
    <!-- 店铺/装修图标 -->
    <view v-else-if="name === 'renovation'" class="icon-building">
      <view class="build-floor"></view>
      <view class="build-floor"></view>
    </view>
    <!-- 钱币图标 -->
    <view v-else-if="name === 'finance' || name === 'payment'" class="icon-money">
      <text class="money-symbol">¥</text>
    </view>
    <!-- 保证金/钱包图标 -->
    <view v-else-if="name === 'deposit'" class="icon-deposit">
      <text class="deposit-symbol">¥</text>
    </view>
    <!-- 工单池图标 -->
    <view v-else-if="name === 'pool'" class="icon-grid">
      <view class="grid-cell"></view>
      <view class="grid-cell"></view>
      <view class="grid-cell"></view>
      <view class="grid-cell"></view>
    </view>
    <!-- 销售图标 -->
    <view v-else-if="name === 'sales'" class="icon-sales">
      <text class="sales-symbol">¥</text>
    </view>
    <!-- 退出图标 -->
    <view v-else-if="name === 'termination'" class="icon-close">
      <view class="close-line close-line-1"></view>
      <view class="close-line close-line-2"></view>
    </view>
    <!-- 默认圆点 -->
    <view v-else class="icon-dot"></view>
  </view>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  name: { type: String, default: 'default' },
  size: { type: String, default: 'medium' },
  bgColor: { type: String, default: 'rgba(43, 90, 237, 0.1)' },
  iconColor: { type: String, default: '#2563EB' }
})

const sizeMap = {
  small:  { width: '64rpx', height: '64rpx', borderRadius: '16rpx' },
  medium: { width: '96rpx', height: '96rpx', borderRadius: '32rpx' },
  large:  { width: '112rpx', height: '112rpx', borderRadius: '36rpx' }
}

const boxStyle = computed(function() {
  var s = sizeMap[props.size] || sizeMap.medium
  return {
    display: 'flex',
    alignItems: 'center',
    justifyContent: 'center',
    backgroundColor: props.bgColor,
    width: s.width,
    height: s.height,
    borderRadius: s.borderRadius,
    '--icon-color': props.iconColor
  }
})
</script>

<style lang="scss">
/* 加号 */
.icon-plus {
  position: relative;
  width: 32rpx;
  height: 32rpx;
}
.plus-h, .plus-v {
  position: absolute;
  background: var(--icon-color, #2563EB);
  border-radius: 2rpx;
}
.plus-h {
  width: 100%;
  height: 4rpx;
  top: 50%;
  transform: translateY(-50%);
}
.plus-v {
  width: 4rpx;
  height: 100%;
  left: 50%;
  transform: translateX(-50%);
}

/* 对勾 */
.icon-check {
  position: relative;
  width: 28rpx;
  height: 28rpx;
}
.check-right, .check-bottom {
  position: absolute;
  background: var(--icon-color, #2563EB);
  border-radius: 2rpx;
}
.check-right {
  width: 12rpx;
  height: 6rpx;
  top: 14rpx;
  left: 4rpx;
  transform: rotate(45deg);
}
.check-bottom {
  width: 22rpx;
  height: 6rpx;
  top: 10rpx;
  left: 10rpx;
  transform: rotate(-45deg);
}

/* 用户 */
.icon-user {
  position: relative;
  width: 32rpx;
  height: 32rpx;
}
.user-head {
  width: 20rpx;
  height: 20rpx;
  background: var(--icon-color, #2563EB);
  border-radius: 50%;
  margin: 0 auto;
}
.user-body {
  width: 28rpx;
  height: 12rpx;
  background: var(--icon-color, #2563EB);
  border-radius: 14rpx 14rpx 0 0;
  margin: 4rpx auto 0;
}

/* 文档 */
.icon-doc {
  width: 28rpx;
  height: 32rpx;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  align-items: flex-start;
}
.doc-line {
  height: 4rpx;
  background: var(--icon-color, #2563EB);
  border-radius: 2rpx;
}

/* 建筑/店铺 */
.icon-building {
  width: 32rpx;
  height: 32rpx;
  display: flex;
  flex-direction: column;
  justify-content: flex-end;
  gap: 2rpx;
}
.build-floor {
  width: 100%;
  height: 12rpx;
  background: var(--icon-color, #2563EB);
  border-radius: 2rpx;
}

/* 钱币 */
.icon-money, .icon-sales {
  display: flex;
  align-items: center;
  justify-content: center;
}
.money-symbol, .sales-symbol {
  font-size: 28rpx;
  font-weight: 700;
  color: #2563EB;
}

/* 网格 */
.icon-grid {
  width: 28rpx;
  height: 28rpx;
  display: flex;
  flex-wrap: wrap;
  gap: 4rpx;
}
.grid-cell {
  width: 11rpx;
  height: 11rpx;
  background: var(--icon-color, #2563EB);
  border-radius: 2rpx;
}

/* 关闭 */
.icon-close {
  position: relative;
  width: 28rpx;
  height: 28rpx;
}
.close-line {
  position: absolute;
  background: var(--icon-color, #2563EB);
  border-radius: 2rpx;
  top: 50%;
  left: 50%;
}
.close-line-1 {
  width: 100%;
  height: 4rpx;
  transform: translate(-50%, -50%) rotate(45deg);
}
.close-line-2 {
  width: 100%;
  height: 4rpx;
  transform: translate(-50%, -50%) rotate(-45deg);
}

/* 默认圆点 */
.icon-dot {
  width: 12rpx;
  height: 12rpx;
  background: var(--icon-color, #2563EB);
  border-radius: 50%;
}

/* 保证金 */
.icon-deposit {
  display: flex;
  align-items: center;
  justify-content: center;
}
.deposit-symbol {
  font-size: 28rpx;
  font-weight: 700;
  color: var(--icon-color, #2563EB);
}
</style>
