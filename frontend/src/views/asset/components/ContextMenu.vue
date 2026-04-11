<template>
  <teleport to="body">
    <div
      v-if="visible"
      class="context-menu"
      :style="menuStyle"
      @contextmenu.prevent
    >
      <div
        v-for="item in items"
        :key="item.key"
        class="context-menu-item"
        :class="{ disabled: item.disabled, danger: item.danger }"
        @click="handleClick(item)"
      >
        <component v-if="item.icon" :is="item.icon" class="context-menu-icon" />
        <span>{{ item.label }}</span>
      </div>
    </div>
  </teleport>
</template>

<script setup>
import { computed, onMounted, onBeforeUnmount } from 'vue'

const props = defineProps({
  visible: { type: Boolean, default: false },
  position: { type: Object, default: () => ({ x: 0, y: 0 }) },
  items: { type: Array, default: () => [] }
})

const emit = defineEmits(['select', 'close'])

// 延迟注册click-outside，避免当前右键事件立即关闭菜单
let clickOutsideReady = false

const menuStyle = computed(() => {
  const maxX = window.innerWidth - 170
  const maxY = window.innerHeight - props.items.length * 36 - 20
  return {
    left: Math.min(props.position.x, maxX) + 'px',
    top: Math.min(props.position.y, maxY) + 'px'
  }
})

function handleClick(item) {
  if (item.disabled) return
  emit('select', item.key)
  emit('close')
}

function handleClickOutside(e) {
  if (!props.visible || !clickOutsideReady) return
  // 如果点击的是菜单本身，不关闭
  if (e.target && e.target.closest && e.target.closest('.context-menu')) return
  emit('close')
}

onMounted(() => {
  // 用 setTimeout 延迟注册，跳过触发菜单的那个事件
  setTimeout(() => {
    clickOutsideReady = true
    document.addEventListener('mousedown', handleClickOutside, true)
  }, 0)
})

onBeforeUnmount(() => {
  document.removeEventListener('mousedown', handleClickOutside, true)
})
</script>

<style scoped>
.context-menu {
  position: fixed;
  z-index: 9999;
  background: #fff;
  border: 1px solid #e4e7ed;
  border-radius: 6px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
  min-width: 150px;
  padding: 4px 0;
}
.context-menu-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 16px;
  font-size: 13px;
  cursor: pointer;
  color: #303133;
}
.context-menu-item:hover { background: #f5f7fa; }
.context-menu-item.disabled { color: #c0c4cc; cursor: not-allowed; }
.context-menu-item.disabled:hover { background: transparent; }
.context-menu-item.danger { color: #f56c6c; }
.context-menu-icon { width: 14px; height: 14px; }
</style>
