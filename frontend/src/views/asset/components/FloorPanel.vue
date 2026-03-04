<template>
  <div class="floor-panel">
    <div class="panel-header">
      <h4 class="panel-title">{{ t('asset.floor.title') }}</h4>
      <div class="header-actions">
        <el-button
          link
          type="primary"
          icon="Plus"
          @click="handleAdd"
          v-hasPermi="['asset:floor:create']"
        >
          {{ t('asset.floor.addFloor') }}
        </el-button>
      </div>
    </div>

    <div class="panel-content">
      <div class="floor-list" v-loading="loading">
        <div
          v-for="floor in floors"
          :key="floor.id"
          class="floor-item"
          :class="{ 'is-selected': selectedId === floor.id, 'is-disabled': floor.status === 0 }"
          @click="handleSelect(floor)"
        >
          <div class="floor-number">
            {{ floor.floorNumber }}F
          </div>
          <div class="floor-info">
            <div class="floor-name">{{ floor.floorName }}</div>
            <div class="floor-meta">
              <span>{{ floor.floorCode || '-' }}</span>
              <el-divider direction="vertical" />
              <span>{{ floor.totalArea || 0 }}{{ t('common.squareMeter') }}</span>
              <el-divider direction="vertical" />
              <span>{{ floor.rentableArea || 0 }}{{ t('common.squareMeter') }}{{ t('asset.floor.rentableSuffix') }}</span>
            </div>
          </div>
          <div class="floor-actions" @click.stop>
            <el-dropdown trigger="click" @command="(cmd) => handleCommand(cmd, floor)">
              <el-button link icon="MoreFilled" />
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="edit" icon="Edit">{{ t('common.edit') }}</el-dropdown-item>
                  <el-dropdown-item command="delete" icon="Delete">{{ t('common.delete') }}</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
        </div>

        <el-empty v-if="!loading && floors.length === 0" :description="t('asset.floor.noFloors')" :image-size="80" />
      </div>
    </div>
  </div>
</template>

<script setup name="FloorPanel">
import { ref, watch, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { getBuildingFloors, deleteFloor as apiDeleteFloor } from '@/api/asset/floor'

const { t } = useI18n()

const props = defineProps({
  buildingId: {
    type: [String, Number],
    default: null
  }
})

const emit = defineEmits(['floor-select', 'floor-add', 'floor-edit', 'floor-delete'])

// 状态
const loading = ref(false)
const selectedId = ref(null)
const floors = ref([])

// 加载楼层列表
function loadFloors() {
  if (!props.buildingId) {
    floors.value = []
    return
  }

  loading.value = true
  getBuildingFloors(props.buildingId)
    .then(response => {
      floors.value = response.data || []
      // 自动选择第一个楼层
      if (floors.value.length > 0 && !selectedId.value) {
        handleSelect(floors.value[0])
      }
    })
    .catch(() => {
      floors.value = []
    })
    .finally(() => {
      loading.value = false
    })
}

// 选择楼层
function handleSelect(floor) {
  if (floor.status === 0) {
    return
  }
  selectedId.value = floor.id
  emit('floor-select', floor)
}

// 新增楼层
function handleAdd() {
  if (!props.buildingId) {
    return
  }
  emit('floor-add')
}

// 处理下拉菜单命令
function handleCommand(command, floor) {
  if (command === 'edit') {
    emit('floor-edit', floor)
  } else if (command === 'delete') {
    emit('floor-delete', floor)
  }
}

// 删除楼层
function handleDeleteFloor(id) {
  loading.value = true
  apiDeleteFloor(id)
    .then(() => {
      if (selectedId.value === id) {
        selectedId.value = null
      }
      loadFloors()
    })
    .finally(() => {
      loading.value = false
    })
}

// 刷新
function refresh() {
  selectedId.value = null
  loadFloors()
}

// 监听建筑物变化
watch(() => props.buildingId, () => {
  selectedId.value = null
  loadFloors()
})

// 暴露方法给父组件
defineExpose({
  refresh,
  deleteFloor: handleDeleteFloor
})
</script>

<style scoped lang="scss">
.floor-panel {
  display: flex;
  flex-direction: column;
  height: 100%;

  .panel-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 16px;
    border-bottom: 1px solid var(--border-base);

    .panel-title {
      margin: 0;
      font-size: 16px;
      font-weight: 600;
      color: var(--text-primary);
    }
  }

  .panel-content {
    flex: 1;
    display: flex;
    flex-direction: column;
    overflow: hidden;
    padding: 12px;

    .floor-list {
      flex: 1;
      overflow-y: auto;

      .floor-item {
        display: flex;
        align-items: center;
        padding: 12px;
        margin-bottom: 8px;
        background: var(--bg-section);
        border-radius: 4px;
        cursor: pointer;
        transition: all 0.2s;

        &:hover {
          background: var(--bg-section);
        }

        &.is-selected {
          background: var(--bg-info-light);
          border: 1px solid #409eff;
        }

        &.is-disabled {
          opacity: 0.6;
          cursor: not-allowed;
        }

        .floor-number {
          width: 50px;
          height: 50px;
          display: flex;
          align-items: center;
          justify-content: center;
          background: var(--bg-card);
          border-radius: 4px;
          color: var(--primary);
          font-size: 16px;
          font-weight: 600;
        }

        .floor-info {
          flex: 1;
          margin-left: 12px;
          overflow: hidden;

          .floor-name {
            font-size: 14px;
            font-weight: 500;
            color: var(--text-primary);
            margin-bottom: 4px;
          }

          .floor-meta {
            font-size: 12px;
            color: var(--text-secondary);

            .el-divider {
              margin: 0 4px;
            }
          }
        }

        .floor-actions {
          margin-left: 8px;
        }
      }
    }
  }
}
</style>
