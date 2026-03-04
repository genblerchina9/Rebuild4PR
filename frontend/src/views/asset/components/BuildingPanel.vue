<template>
  <div class="building-panel">
    <div class="panel-header">
      <h4 class="panel-title">{{ t('asset.building.title') }}</h4>
      <div class="header-actions">
        <el-button
          link
          type="primary"
          icon="Plus"
          @click="handleAdd"
          v-hasPermi="['asset:building:create']"
        >
          {{ t('common.add') }}
        </el-button>
      </div>
    </div>

    <div class="panel-content">
      <el-input
        v-model="filterText"
        :placeholder="t('asset.building.searchPlaceholder')"
        prefix-icon="Search"
        clearable
        class="search-input"
      />

      <div class="building-list" v-loading="loading">
        <div
          v-for="building in filteredBuildings"
          :key="building.id"
          class="building-item"
          :class="{ 'is-selected': selectedId === building.id }"
          @click="handleSelect(building)"
        >
          <div class="building-icon">
            <el-icon><Building2 /></el-icon>
          </div>
          <div class="building-info">
            <div class="building-name">{{ building.buildingName }}</div>
            <div class="building-meta">
              <span>{{ building.buildingCode }}</span>
              <el-divider direction="vertical" />
              <span>{{ t('asset.building.floorUnit', { count: building.floorCount || 0 }) }}</span>
              <el-divider direction="vertical" />
              <span>{{ building.totalArea || 0 }}{{ t('common.squareMeter') }}</span>
            </div>
          </div>
          <div class="building-actions" @click.stop>
            <el-dropdown trigger="click" @command="(cmd) => handleCommand(cmd, building)">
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

        <el-empty v-if="!loading && filteredBuildings.length === 0" :description="t('asset.building.noBuildings')" :image-size="80" />
      </div>
    </div>
  </div>
</template>

<script setup name="BuildingPanel">
import { ref, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { getBuildingList, deleteBuilding as apiDeleteBuilding } from '@/api/asset/building'

const { t } = useI18n()

const props = defineProps({
  orgId: {
    type: [String, Number],
    default: null
  }
})

const emit = defineEmits(['building-select', 'building-edit', 'building-delete'])

// 状态
const loading = ref(false)
const filterText = ref('')
const selectedId = ref(null)
const buildings = ref([])

// 过滤后的建筑物列表
const filteredBuildings = computed(() => {
  if (!filterText.value) {
    return buildings.value
  }
  const text = filterText.value.toLowerCase()
  return buildings.value.filter(b =>
    b.buildingName?.toLowerCase().includes(text) ||
    b.buildingCode?.toLowerCase().includes(text)
  )
})

// 加载建筑物列表
function loadBuildings() {
  loading.value = true
  const params = {}
  if (props.orgId != null) {
    params.orgId = props.orgId
  }
  getBuildingList(params)
    .then(response => {
      buildings.value = response.data || []
    })
    .catch(() => {})
    .finally(() => {
      loading.value = false
    })
}

// 监听 orgId 变化（含初始值），重新加载并清空选中
watch(() => props.orgId, () => {
  selectedId.value = null
  loadBuildings()
}, { immediate: true })

// 选择建筑物
function handleSelect(building) {
  selectedId.value = building.id
  emit('building-select', building)
}

// 新增建筑物
function handleAdd() {
  emit('building-edit', null)
}

// 处理下拉菜单命令
function handleCommand(command, building) {
  if (command === 'edit') {
    emit('building-edit', building)
  } else if (command === 'delete') {
    emit('building-delete', building)
  }
}

// 删除建筑物
function handleDeleteBuilding(id) {
  loading.value = true
  apiDeleteBuilding(id)
    .then(() => {
      if (selectedId.value === id) {
        selectedId.value = null
      }
      loadBuildings()
    })
    .finally(() => {
      loading.value = false
    })
}

// 刷新
function refresh() {
  loadBuildings()
}

// 暴露方法给父组件
defineExpose({
  refresh,
  deleteBuilding: handleDeleteBuilding
})

// watch immediate 已在初始化时加载，无需 onMounted 重复加载
</script>

<style scoped lang="scss">
.building-panel {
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

    .search-input {
      margin-bottom: 12px;
    }

    .building-list {
      flex: 1;
      overflow-y: auto;

      .building-item {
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

        .building-icon {
          width: 40px;
          height: 40px;
          display: flex;
          align-items: center;
          justify-content: center;
          background: var(--bg-card);
          border-radius: 4px;
          color: var(--primary);
          font-size: 20px;
        }

        .building-info {
          flex: 1;
          margin-left: 12px;
          overflow: hidden;

          .building-name {
            font-size: 14px;
            font-weight: 500;
            color: var(--text-primary);
            margin-bottom: 4px;
          }

          .building-meta {
            font-size: 12px;
            color: var(--text-secondary);

            .el-divider {
              margin: 0 4px;
            }
          }
        }

        .building-actions {
          margin-left: 8px;
        }
      }
    }
  }
}
</style>
