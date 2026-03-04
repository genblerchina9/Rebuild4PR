<template>
  <Teleport to="body">
    <div
      v-if="visible"
      class="context-menu-overlay"
      @click="handleClose"
      @contextmenu.prevent="handleClose"
    >
      <div
        class="context-menu"
        :style="menuStyle"
        @click.stop
      >
        <template v-for="(item, index) in filteredItems" :key="index">
          <div v-if="item.divider" class="context-menu-divider" />
          <div
            v-else
            class="context-menu-item"
            :class="{ 'is-disabled': item.disabled }"
            :title="item.disabled ? t(item.disabledTip) : ''"
            @click="handleAction(item)"
          >
            <el-icon class="menu-icon"><component :is="item.icon" /></el-icon>
            <span class="menu-label">{{ t(item.label) }}</span>
            <el-tag v-if="item.disabled" size="small" type="warning" class="menu-tag">{{ t('merchant.workbench.approvalInProgress') }}</el-tag>
          </div>
        </template>
        <div v-if="filteredItems.length === 0" class="context-menu-empty">
          {{ t('merchant.workbench.noAvailableActions') }}
        </div>
      </div>
    </div>
  </Teleport>
</template>

<script setup>
import { computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { useUserStore } from '@/stores/user'
import { getAvailableActions } from '@/config/merchantWorkbench'
import {
  Tickets, ChatDotRound, Plus, Document, Close, Upload, Download
} from '@element-plus/icons-vue'

const props = defineProps({
  visible: { type: Boolean, default: false },
  position: { type: Object, default: () => ({ x: 0, y: 0 }) },
  assetDetail: { type: Object, default: null },
  pendingApprovals: { type: Array, default: () => [] }
})

const { t } = useI18n()
const emit = defineEmits(['action', 'close'])

const userStore = useUserStore()

const filteredItems = computed(() => {
  if (!props.assetDetail) return []
  return getAvailableActions(
    props.assetDetail,
    props.pendingApprovals,
    (perm) => userStore.hasPermission(perm)
  )
})

const menuStyle = computed(() => {
  const x = props.position.x
  const y = props.position.y
  // Prevent menu from going off-screen
  const maxX = window.innerWidth - 200
  const maxY = window.innerHeight - 300
  return {
    left: `${Math.min(x, maxX)}px`,
    top: `${Math.min(y, maxY)}px`
  }
})

const handleAction = (item) => {
  if (item.disabled) return
  emit('action', item.action)
  emit('close')
}

const handleClose = () => {
  emit('close')
}
</script>

<style scoped lang="scss">
.context-menu-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 9999;
}

.context-menu {
  position: fixed;
  min-width: 180px;
  background: var(--bg-card);
  border-radius: 4px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.15);
  padding: 4px 0;
  z-index: 10000;

  .context-menu-item {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 8px 16px;
    cursor: pointer;
    font-size: 13px;
    color: var(--text-primary);
    transition: background 0.15s;

    &:hover {
      background: var(--bg-section);
    }

    &.is-disabled {
      color: var(--text-placeholder);
      cursor: not-allowed;

      &:hover {
        background: transparent;
      }
    }

    .menu-icon {
      font-size: 14px;
      color: var(--text-regular);
    }

    .menu-label {
      flex: 1;
    }

    .menu-tag {
      margin-left: 4px;
      transform: scale(0.85);
    }
  }

  .context-menu-divider {
    height: 1px;
    background: var(--border-light);
    margin: 4px 0;
  }

  .context-menu-empty {
    padding: 12px 16px;
    text-align: center;
    color: var(--text-secondary);
    font-size: 13px;
  }
}
</style>
