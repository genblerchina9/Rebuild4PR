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
  if (!props.visible) return
  emit('close')
}

onMounted(() => {
  document.addEventListener('click', handleClickOutside, true)
  document.addEventListener('contextmenu', handleClickOutside, true)
})

onBeforeUnmount(() => {
  document.removeEventListener('click', handleClickOutside, true)
  document.removeEventListener('contextmenu', handleClickOutside, true)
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
