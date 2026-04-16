<template>
  <div class="floor-tab-selector">
    <div class="selector-content">
      <span class="bar-label">{{ t('asset.floor.title') }}</span>
      <el-select
        v-if="floors.length > 0"
        v-model="activeFloorId"
        :placeholder="t('asset.floor.noFloors')"
        filterable
        style="width: 160px"
        :disabled="disabled"
      >
        <el-option
          v-for="floor in floors"
          :key="floor.id"
          :label="floor.floorName"
          :value="floor.id"
          :disabled="floor.status === 0"
        >
          <div style="display: flex; justify-content: space-between; align-items: center;">
            <span>{{ floor.floorName }}</span>
            <span style="color: #999; font-size: 12px;">{{ floor.floorCode || '-' }}</span>
          </div>
        </el-option>
      </el-select>

      <el-dropdown trigger="click" @command="handleCommand" v-if="activeFloorId">
        <el-button link class="floor-action-btn"><Icon name="MoreVertical" :size="14" /></el-button>
        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item command="edit"><Icon name="Pencil" :size="14" style="margin-right:6px" />{{ t('common.edit') }}</el-dropdown-item>
            <el-dropdown-item command="delete"><Icon name="Trash2" :size="14" style="margin-right:6px;color:var(--danger)" />{{ t('common.delete') }}</el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>

      <span v-else-if="!loading" class="no-floors">
        {{ t('asset.floor.noFloors') }}
      </span>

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
import { ref, watch, computed, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import { MoreFilled, Loading } from '@element-plus/icons-vue'
import Icon from '@/components/Icon/index.vue'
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
  get: () => {
    console.log('[FloorTabSelector] activeFloorId getter, props.modelValue:', props.modelValue)
    return props.modelValue
  },
  set: (val) => {
    console.log('[FloorTabSelector] activeFloorId setter:', val)
    emit('update:modelValue', val)
  }
})

async function loadFloors() {
  if (!props.buildingId) {
    console.log('[FloorTabSelector] loadFloors: no buildingId, clearing floors')
    floors.value = []
    return
  }

  loading.value = true
  console.log('[FloorTabSelector] loadFloors: calling API with buildingId:', props.buildingId)
  try {
    const res = await getBuildingFloors(props.buildingId)
    console.log('[FloorTabSelector] loadFloors: API response:', res)
    floors.value = res.data || []
    console.log('[FloorTabSelector] loadFloors: floors set to:', floors.value)
    console.log('[FloorTabSelector] loadFloors: first floor detail:', JSON.stringify(floors.value[0]))
    console.log('[FloorTabSelector] loadFloors: first floor id type:', typeof floors.value[0]?.id, floors.value[0]?.id)
  } catch (error) {
    console.error(t('asset.floor.loadFailed'), error)
    floors.value = []
  } finally {
    loading.value = false
  }
}

function handleSelectChange(floorId) {
  console.log('[FloorTabSelector] handleSelectChange:', floorId)
  if (props.disabled) return
  emit('update:modelValue', floorId)
}

function handleAddFloor() {
  emit('add-floor')
}

function handleCommand(command) {
  const currentFloor = floors.value.find(f => f.id === activeFloorId.value)
  console.log('[FloorTabSelector] handleCommand:', command, 'currentFloor:', currentFloor)
  if (command === 'edit') {
    emit('edit-floor', currentFloor)
  } else if (command === 'delete') {
    emit('delete-floor', currentFloor)
  }
}

function refresh() {
  loadFloors()
}

watch(() => props.buildingId, (newVal) => {
  console.log('[FloorTabSelector] buildingId changed to:', newVal)
  emit('update:modelValue', null)
  loadFloors()
}, { immediate: true })

// 确保加载完楼层后自动选中第一个
watch(floors, async (newFloors) => {
  console.log('[FloorTabSelector] floors changed, count:', newFloors.length)
  if (newFloors.length > 0 && !props.modelValue) {
    await nextTick()
    const firstValidFloor = newFloors.find(f => f.status !== 0)
    if (firstValidFloor) {
      console.log('[FloorTabSelector] auto-selecting first floor:', firstValidFloor.id, typeof firstValidFloor.id, firstValidFloor.floorName)
      emit('update:modelValue', String(firstValidFloor.id))
    }
  }
})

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
    gap: 8px;
  }

  .bar-label {
    font-size: 14px;
    color: var(--text-secondary);
    flex-shrink: 0;
    margin-right: 4px;
  }

  .floor-action-btn {
    padding: 4px;
    margin-left: 2px;
  }

  .no-floors {
    color: var(--text-secondary);
    font-size: 14px;
  }

  .add-floor-btn {
    flex-shrink: 0;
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

<style lang="scss">
// 下拉选项样式（非scoped，因为el-select teleported）
.floor-option {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;

  .floor-option-name {
    flex: 1;
    font-weight: 500;
  }

  .floor-option-meta {
    font-size: 12px;
    color: var(--text-secondary);
  }

  .more-icon {
    font-size: 14px;
    color: var(--text-secondary);
    cursor: pointer;
    padding: 4px;

    &:hover {
      color: var(--primary);
    }
  }
}
</style>
