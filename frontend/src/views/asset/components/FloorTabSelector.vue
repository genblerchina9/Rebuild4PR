<template>
  <div class="floor-tab-selector">
    <div class="selector-content">
      <el-tabs
        v-if="floors.length > 0"
        v-model="activeFloorId"
        type="card"
        class="floor-tabs"
        :class="{ 'floor-tabs--disabled': disabled }"
        @tab-change="handleTabChange"
      >
        <el-tab-pane
          v-for="floor in floors"
          :key="floor.id"
          :name="floor.id"
          :disabled="floor.status === 0"
        >
          <template #label>
            <div class="tab-label">
              <span class="floor-number">{{ formatFloorNumber(floor.floorNumber) }}</span>
              <el-dropdown
                trigger="click"
                @command="(cmd) => handleCommand(cmd, floor)"
                @click.stop
              >
                <el-icon class="more-icon" @click.stop><MoreFilled /></el-icon>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item command="edit" icon="Edit">{{ t('common.edit') }}</el-dropdown-item>
                    <el-dropdown-item command="delete" icon="Trash2">{{ t('common.delete') }}</el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
            </div>
          </template>
        </el-tab-pane>
      </el-tabs>

      <div v-else-if="!loading" class="no-floors">
        <span>{{ t('asset.floor.noFloors') }}</span>
      </div>

      <el-button
        link
        type="primary"
        icon="Plus"
        class="add-floor-btn"
        @click="handleAddFloor"
        v-hasPermi="['asset:floor:create']"
      >
        {{ t('asset.floor.addFloor') }}
      </el-button>
    </div>

    <div v-if="loading" class="loading-mask">
      <el-icon class="is-loading"><Loading /></el-icon>
    </div>
  </div>
</template>

<script setup name="FloorTabSelector">
import { ref, watch, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { MoreFilled, Loading } from '@element-plus/icons-vue'
import { getBuildingFloors } from '@/api/asset/floor'

const { t } = useI18n()

const props = defineProps({
  buildingId: {
    type: [String, Number],
    default: null
  },
  modelValue: {
    type: [String, Number],
    default: null
  },
  disabled: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['update:modelValue', 'add-floor', 'edit-floor', 'delete-floor'])

const loading = ref(false)
const floors = ref([])
const activeFloorId = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

function formatFloorNumber(num) {
  if (num === null || num === undefined) return '-'
  if (num < 0) return `B${Math.abs(num)}`
  return `${num}F`
}

async function loadFloors() {
  if (!props.buildingId) {
    floors.value = []
    return
  }

  loading.value = true
  try {
    const res = await getBuildingFloors(props.buildingId)
    floors.value = res.data || []

    // 自动选择第一个楼层
    if (floors.value.length > 0 && !props.modelValue) {
      const firstValidFloor = floors.value.find(f => f.status !== 0)
      if (firstValidFloor) {
        emit('update:modelValue', firstValidFloor.id)
      }
    }
  } catch (error) {
    console.error(t('asset.floor.loadFailed'), error)
    floors.value = []
  } finally {
    loading.value = false
  }
}

function handleTabChange(floorId) {
  if (props.disabled) return
  emit('update:modelValue', floorId)
}

function handleAddFloor() {
  emit('add-floor')
}

function handleCommand(command, floor) {
  console.log('[FloorTabSelector] handleCommand:', command, 'floor:', floor?.id, floor?.floorName)
  if (command === 'edit') {
    emit('edit-floor', floor)
  } else if (command === 'delete') {
    emit('delete-floor', floor)
  }
}

function refresh() {
  loadFloors()
}

watch(() => props.buildingId, () => {
  emit('update:modelValue', null)
  loadFloors()
}, { immediate: true })

defineExpose({
  refresh
})
</script>

<style scoped lang="scss">
.floor-tab-selector {
  position: relative;
  display: flex;
  align-items: center;
  padding: 0 12px;
  background: var(--bg-card);
  border-bottom: 1px solid var(--border-base);
  min-height: 48px;

  .selector-content {
    display: flex;
    align-items: center;
    flex: 1;
    overflow: hidden;
  }

  .floor-tabs--disabled {
    pointer-events: none;
    opacity: 0.6;
  }

  .floor-tabs {
    flex: 1;
    overflow: hidden;

    :deep(.el-tabs__header) {
      margin: 0;
      border: none;
    }

    :deep(.el-tabs__nav-wrap) {
      &::after {
        display: none;
      }
    }

    :deep(.el-tabs__nav-scroll) {
      overflow-x: auto;

      &::-webkit-scrollbar {
        height: 4px;
      }

      &::-webkit-scrollbar-thumb {
        background: var(--border-base);
        border-radius: 2px;
      }
    }

    :deep(.el-tabs__item) {
      padding: 0 16px;
      height: 36px;
      line-height: 36px;
      border: 1px solid var(--border-base);
      border-radius: 4px 4px 0 0;
      margin-right: 4px;

      &.is-active {
        background: var(--bg-info-light);
        border-color: var(--primary);
        color: var(--primary);
      }

      &.is-disabled {
        opacity: 0.5;
        cursor: not-allowed;
      }
    }
  }

  .tab-label {
    display: flex;
    align-items: center;
    gap: 6px;

    .floor-number {
      font-weight: 500;
    }

    .more-icon {
      font-size: 14px;
      color: var(--text-secondary);
      cursor: pointer;
      opacity: 0;
      transition: opacity 0.2s;

      &:hover {
        color: var(--primary);
      }
    }
  }

  :deep(.el-tabs__item:hover) {
    .more-icon {
      opacity: 1;
    }
  }

  :deep(.el-tabs__item.is-active) {
    .more-icon {
      opacity: 1;
    }
  }

  .no-floors {
    color: var(--text-secondary);
    font-size: 14px;
    padding: 0 12px;
  }

  .add-floor-btn {
    flex-shrink: 0;
    margin-left: 12px;
  }

  .loading-mask {
    position: absolute;
    inset: 0;
    display: flex;
    align-items: center;
    justify-content: center;
    background: var(--bg-overlay);

    .el-icon {
      font-size: 20px;
      color: var(--primary);
    }
  }
}
</style>
