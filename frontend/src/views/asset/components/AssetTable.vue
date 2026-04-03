<template>
  <div class="asset-table-container">
    <!-- 筛选栏 -->
    <div class="filter-bar">
      <el-input
        v-model="searchText"
        :placeholder="t('asset.table.searchPlaceholder')"
        clearable
        prefix-icon="Search"
        style="width: 200px"
      />
      <el-select
        v-model="filterType"
        :placeholder="t('asset.table.typeFilter')"
        clearable
        style="width: 120px"
      >
        <el-option
          v-for="type in assetTypeOptions"
          :key="type.value"
          :label="type.label"
          :value="type.value"
        />
      </el-select>
      <el-select
        v-model="filterStatus"
        :placeholder="t('asset.table.statusFilter')"
        clearable
        style="width: 100px"
      >
        <el-option
          v-for="status in statusOptions"
          :key="status.value"
          :label="status.label"
          :value="status.value"
        />
      </el-select>
    </div>

    <!-- 表格 -->
    <el-table
      :data="filteredAssets"
      v-loading="loading"
      stripe
      border
      height="100%"
      @row-click="handleRowClick"
    >
      <el-table-column prop="assetType" :label="t('asset.table.columnType')" width="100" align="center">
        <template #default="{ row }">
          <el-tag
            size="small"
            :style="{
              backgroundColor: getTypeColor(row.assetType) + '1A',
              borderColor: getTypeColor(row.assetType),
              color: getTypeColor(row.assetType),
              fontWeight: 600
            }"
          >
            {{ getTypeLabel(row.assetType) }}
          </el-tag>
        </template>
      </el-table-column>

      <el-table-column prop="code" :label="t('asset.table.columnCode')" width="120" sortable show-overflow-tooltip />

      <el-table-column prop="name" :label="t('asset.table.columnName')" min-width="150" sortable show-overflow-tooltip />

      <el-table-column prop="area" :label="t('asset.table.columnArea')" width="100" align="right">
        <template #default="{ row }">
          {{ row.area ? row.area.toFixed(2) + t('common.squareMeter') : '-' }}
        </template>
      </el-table-column>

      <el-table-column prop="rentableArea" :label="t('asset.table.columnRentableArea')" width="120" align="right">
        <template #default="{ row }">
          {{ (row.extraData && row.extraData.rentableArea) ? Number(row.extraData.rentableArea).toFixed(2) + t('common.squareMeter') : '-' }}
        </template>
      </el-table-column>

      <el-table-column prop="status" :label="t('asset.table.columnStatus')" width="90" align="center">
        <template #default="{ row }">
          <el-tag :type="getStatusType(row.status)" size="small">
            {{ getStatusLabel(row.status) }}
          </el-tag>
        </template>
      </el-table-column>

      <el-table-column :label="t('asset.table.columnOperation')" width="100" align="center" fixed="right">
        <template #default="{ row }">
          <div class="op-cell">
            <el-button link type="primary" size="small" @click.stop="handleEdit(row)">
              {{ t('common.edit') }}
            </el-button>
            <el-dropdown trigger="click" @command="(cmd) => handleCommand(cmd, row)">
              <el-button link type="info" size="small" class="op-more" @click.stop>
                <Icon name="MoreVertical" :size="14" />
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="delete">
                    <Icon name="Trash2" :size="14" style="margin-right: 6px; color: var(--el-color-danger);" />
                    {{ t('common.delete') }}
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
        </template>
      </el-table-column>

      <template #empty>
        <el-empty :description="t('asset.table.noData')" :image-size="80" />
      </template>
    </el-table>
  </div>
</template>

<script setup name="AssetTable">
import { ref, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import Icon from '@/components/Icon/index.vue'
import { ASSET_TYPES, ASSET_STATUS } from '@/config/assetTypes'

const { t } = useI18n()

const props = defineProps({
  assets: {
    type: Array,
    default: () => []
  },
  loading: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['edit', 'delete', 'row-click'])

// 筛选状态
const searchText = ref('')
const filterType = ref('')
const filterStatus = ref('')

// 资产类型选项
const assetTypeOptions = computed(() => {
  return Object.values(ASSET_TYPES).map(item => ({
    value: item.type,
    label: t(item.label)
  }))
})

// 状态选项
const statusOptions = computed(() => {
  return Object.values(ASSET_STATUS).map(item => ({
    value: item.value,
    label: t(item.label)
  }))
})

// 过滤后的资产列表
const filteredAssets = computed(() => {
  let result = [...props.assets]

  // 搜索过滤
  if (searchText.value) {
    const keyword = searchText.value.toLowerCase()
    result = result.filter(item =>
      (item.code && item.code.toLowerCase().includes(keyword)) ||
      (item.name && item.name.toLowerCase().includes(keyword))
    )
  }

  // 类型过滤
  if (filterType.value) {
    result = result.filter(item => item.assetType === filterType.value)
  }

  // 状态过滤
  if (filterStatus.value) {
    result = result.filter(item => item.status === filterStatus.value)
  }

  return result
})

// 获取类型颜色
function getTypeColor(type) {
  const config = ASSET_TYPES[type]
  return config ? config.color : '#909399'
}

// 获取类型标签
function getTypeLabel(type) {
  const config = ASSET_TYPES[type]
  return config ? t(config.label) : type
}

// 获取状态类型 (Element Plus tag type)
function getStatusType(status) {
  const typeMap = {
    AVAILABLE: 'success',
    RENTED: '',
    MAINTENANCE: 'warning',
    RESERVED: 'info'
  }
  return typeMap[status] || 'info'
}

// 获取状态标签
function getStatusLabel(status) {
  const config = ASSET_STATUS[status]
  return config ? t(config.label) : status
}

function handleEdit(row) {
  emit('edit', row)
}

function handleDelete(row) {
  emit('delete', row)
}

function handleCommand(cmd, row) {
  switch (cmd) {
    case 'delete':
      handleDelete(row)
      break
  }
}

function handleRowClick(row) {
  emit('row-click', row)
}
</script>

<style scoped lang="scss">
.asset-table-container {
  display: flex;
  flex-direction: column;
  height: 100%;
  overflow: hidden;

  .filter-bar {
    display: flex;
    gap: 12px;
    padding: 12px 16px;
    background: var(--bg-card);
    border-bottom: 1px solid var(--border-base);
    flex-shrink: 0;
  }

  .el-table {
    flex: 1;

    :deep(.el-table__header th) {
      background: var(--bg-section);
      font-weight: 600;
    }

    :deep(.el-table__row) {
      cursor: pointer;

      &:hover {
        background: var(--bg-info-light);
      }
    }
  }

  .op-cell {
    display: inline-flex;
    align-items: center;
    gap: 2px;
  }

  .op-more {
    padding: 2px 4px !important;
  }
}
</style>
