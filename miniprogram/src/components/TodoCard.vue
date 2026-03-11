<template>
  <view class="todo-card" @click="$emit('click')">
    <!-- left color bar -->
    <view class="todo-card__bar" :style="{ backgroundColor: barColor }"></view>

    <!-- content area -->
    <view class="todo-card__body">
      <text class="todo-card__title">{{ title }}</text>
      <text class="todo-card__desc">{{ desc }}</text>
    </view>

    <!-- right badge + arrow -->
    <view class="todo-card__right">
      <view v-if="badge" :class="['todo-card__badge', 'todo-card__badge--' + badgeType]">
        <text class="todo-card__badge-text">{{ badge }}</text>
      </view>
      <text class="todo-card__arrow">&#x203A;</text>
    </view>
  </view>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  title: {
    type: String,
    default: ''
  },
  desc: {
    type: String,
    default: ''
  },
  badge: {
    type: String,
    default: ''
  },
  badgeType: {
    type: String,
    default: 'info'
  },
  color: {
    type: String,
    default: 'primary'
  }
})

defineEmits(['click'])

const colorMap = {
  primary: '#2563EB',
  success: '#10B981',
  warning: '#F59E0B',
  danger: '#EF4444',
  info: '#64748B'
}

const barColor = computed(() => colorMap[props.color] || props.color)
</script>

<style lang="scss" scoped>
.todo-card {
  display: flex;
  align-items: center;
  background: rgba(255, 255, 255, 0.7);
  backdrop-filter: blur(20rpx);
  -webkit-backdrop-filter: blur(20rpx);
  border-radius: 24rpx;
  padding: 24rpx 24rpx 24rpx 0;
  margin-bottom: 16rpx;
  box-shadow: 0 4rpx 16rpx rgba(0, 0, 0, 0.08);
  border: 1rpx solid rgba(255, 255, 255, 0.5);
  overflow: hidden;
}

.todo-card__bar {
  width: 8rpx;
  min-height: 72rpx;
  border-radius: 0 4rpx 4rpx 0;
  margin-right: 20rpx;
  flex-shrink: 0;
  align-self: stretch;
}

.todo-card__body {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.todo-card__title {
  font-size: 28rpx;
  font-weight: 500;
  color: #1A1A2E;
  line-height: 1.4;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.todo-card__desc {
  font-size: 22rpx;
  color: #8E8EA0;
  margin-top: 6rpx;
  line-height: 1.4;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.todo-card__right {
  display: flex;
  align-items: center;
  flex-shrink: 0;
  margin-left: 16rpx;
}

.todo-card__badge {
  padding: 4rpx 16rpx;
  border-radius: 8rpx;
  margin-right: 8rpx;
}

.todo-card__badge-text {
  font-size: 22rpx;
  white-space: nowrap;
}

.todo-card__badge--primary {
  background: rgba(37, 99, 235, 0.1);
  .todo-card__badge-text { color: #2563EB; }
}

.todo-card__badge--success {
  background: rgba(16, 185, 129, 0.1);
  .todo-card__badge-text { color: #10B981; }
}

.todo-card__badge--warning {
  background: rgba(245, 158, 11, 0.1);
  .todo-card__badge-text { color: #F59E0B; }
}

.todo-card__badge--danger {
  background: rgba(239, 68, 68, 0.1);
  .todo-card__badge-text { color: #EF4444; }
}

.todo-card__badge--info {
  background: rgba(100, 116, 139, 0.1);
  .todo-card__badge-text { color: #64748B; }
}

.todo-card__arrow {
  font-size: 36rpx;
  color: #B8B8CC;
  line-height: 1;
}
</style>
