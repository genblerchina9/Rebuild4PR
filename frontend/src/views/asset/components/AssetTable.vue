<template>
  <div class="asset-table-container">
    <!-- 筛选栏 -->
    <div class="filter-bar">
      <el-input
        v-model="searchText"
        placeholder="搜索编码或名称"
        clearable
        prefix-icon="Search"
        style="width: 200px"
      />
      <el-select
        v-model="filterType"
        placeholder="资产类型"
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
        placeholder="状态"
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
      <el-table-column prop="assetType" label="类型" width="100" align="center">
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

      <el-table-column prop="code" label="编码" width="120" show-overflow-tooltip />

      <el-table-column prop="name" label="名称" min-width="150" show-overflow-tooltip />

      <el-table-column prop="area" label="面积" width="100" align="right">
        <template #default="{ row }">
          {{ row.area ? row.area.toFixed(2) + '㎡' : '-' }}
        </template>
      </el-table-column>

      <el-table-column prop="rentableArea" label="可租面积" width="100" align="right">
        <template #default="{ row }">
          {{ row.rentableArea ? row.rentableArea.toFixed(2) + '㎡' : '-' }}
        </template>
      </el-table-column>

      <el-table-column prop="status" label="状态" width="90" align="center">
        <template #default="{ row }">
          <el-tag :type="getStatusType(row.status)" size="small">
            {{ getStatusLabel(row.status) }}
          </el-tag>
        </template>
      </el-table-column>

      <el-table-column label="操作" width="140" align="center" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" size="small" @click.stop="handleEdit(row)">
            编辑
          </el-button>
          <el-button link type="danger" size="small" @click.stop="handleDelete(row)">
            删除
          </el-button>
        </template>
      </el-table-column>

      <template #empty>
        <el-empty description="暂无资产数据" :image-size="80" />
      </template>
    </el-table>
  </div>
</template>

<script setup name="AssetTable">
import { ref, computed } from 'vue'
import { ASSET_TYPES, ASSET_STATUS } from '@/config/assetTypes'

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
    label: item.label
  }))
})

// 状态选项
const statusOptions = computed(() => {
  return Object.values(ASSET_STATUS).map(item => ({
    value: item.value,
    label: item.label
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
  return config ? config.label : type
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
  return config ? config.label : status
}

function handleEdit(row) {
  emit('edit', row)
}

function handleDelete(row) {
  emit('delete', row)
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
    background: #fff;
    border-bottom: 1px solid #e4e7ed;
    flex-shrink: 0;
  }

  .el-table {
    flex: 1;

    :deep(.el-table__header th) {
      background: #f5f7fa;
      font-weight: 600;
    }

    :deep(.el-table__row) {
      cursor: pointer;

      &:hover {
        background: #ecf5ff;
      }
    }
  }
}
</style>
