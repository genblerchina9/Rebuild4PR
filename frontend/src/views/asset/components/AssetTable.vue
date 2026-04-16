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

    <!-- 多选工具栏 -->
    <div class="multi-select-bar" v-if="selectedRows.length > 0">
      <span class="selected-count">{{ t('asset.splitMerge.sourceCount') }}: {{ selectedRows.length }}</span>
      <el-button size="small" type="success" @click="handleMergeSelected" :disabled="selectedRows.length < 2">
        {{ t('asset.splitMerge.actions.merge') }}
      </el-button>
      <el-button size="small" @click="clearSelection">{{ t('common.cancel') }}</el-button>
    </div>

    <!-- 工具栏 -->
    <div class="table-toolbar" v-if="filteredAssets.length > 0">
      <vxe-toolbar ref="toolbarRef" export print custom>
        <template #tools>
          <el-button circle :title="isFullscreen ? '退出全屏' : '全屏'" @click="toggleFullscreen">
            <Icon :name="isFullscreen ? 'Minimize' : 'Maximize'" :size="14" />
          </el-button>
        </template>
      </vxe-toolbar>
    </div>

    <!-- 表格 -->
    <div class="table-wrapper" v-loading="loading">
      <vxe-table
        ref="tableRef"
        :data="pagedAssets"
        :export-config="{}"
        :print-config="{}"
        :checkbox-config="{ highlight: true }"
        @checkbox-change="handleCheckboxChange"
        @checkbox-all="handleCheckboxChange"
        @cell-click="handleCellClick"
      >
        <vxe-column type="checkbox" width="40" />
        <vxe-column field="assetType" :title="t('asset.table.columnType')" min-width="100" align="center">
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
        </vxe-column>

        <vxe-column field="code" :title="t('asset.table.columnCode')" min-width="120" sortable show-overflow />

        <vxe-column field="name" :title="t('asset.table.columnName')" min-width="150" sortable show-overflow />

        <vxe-column field="deptName" :title="t('asset.table.columnManagementDept')" min-width="120" align="center" show-overflow>
          <template #default="{ row }">
            {{ (row.extraData && (row.extraData.deptName || row.extraData.deptId)) ? (row.extraData.deptName || row.extraData.deptId) : '-' }}
          </template>
        </vxe-column>

        <vxe-column field="area" :title="t('asset.table.columnArea')" min-width="100" align="right">
          <template #default="{ row }">
            {{ row.area ? row.area.toFixed(2) + t('common.squareMeter') : '-' }}
          </template>
        </vxe-column>

        <vxe-column field="rentableArea" :title="t('asset.table.columnRentableArea')" min-width="120" align="right">
          <template #default="{ row }">
            {{ (row.extraData && row.extraData.rentableArea) ? Number(row.extraData.rentableArea).toFixed(2) + t('common.squareMeter') : '-' }}
          </template>
        </vxe-column>

        <vxe-column field="status" :title="t('asset.table.columnStatus')" min-width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)" size="small">
              {{ getStatusLabel(row.status) }}
            </el-tag>
          </template>
        </vxe-column>

        <vxe-column :title="t('asset.table.columnOperation')" width="120" align="center" fixed="right">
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
                    <el-dropdown-item v-if="SPLITABLE_TYPES.includes(row.assetType)" command="split">
                      <Icon name="Copy" :size="14" style="margin-right: 6px; color: var(--el-color-primary);" />
                      {{ t('asset.splitMerge.actions.split') }}
                    </el-dropdown-item>
                    <el-dropdown-item command="lineage" v-if="SPLITABLE_TYPES.includes(row.assetType)">
                      <Icon name="GitBranch" :size="14" style="margin-right: 6px; color: var(--el-color-success);" />
                      {{ t('asset.splitMerge.actions.lineage') }}
                    </el-dropdown-item>
                    <el-dropdown-item command="delete">
                      <Icon name="Trash2" :size="14" style="margin-right: 6px; color: var(--el-color-danger);" />
                      {{ t('common.delete') }}
                    </el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
            </div>
          </template>
        </vxe-column>

        <template #empty>
          <el-empty :description="t('asset.table.noData')" :image-size="80" />
        </template>
      </vxe-table>
    </div>

    <!-- 分页 -->
    <div class="pagination-wrapper" v-if="filteredAssets.length > 0">
      <el-pagination
        v-model:current-page="currentPage"
        v-model:page-size="pageSize"
        :page-sizes="[10, 20, 50, 100]"
        :total="filteredAssets.length"
        layout="total, sizes, prev, pager, next, jumper"
        background
        size="small"
      />
    </div>
  </div>
</template>

<script setup name="AssetTable">
import { ref, computed, watch, nextTick } from 'vue'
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

const emit = defineEmits(['edit', 'delete', 'row-click', 'split', 'merge', 'lineage'])

// 可拆分的资产类型
const SPLITABLE_TYPES = ['SHOP', 'SHARED_SPACE', 'WAREHOUSE']

// 多选状态
const selectedRows = ref([])
const tableRef = ref(null)
const toolbarRef = ref(null)

// 分页
const currentPage = ref(1)
const pageSize = ref(20)

// 筛选条件变化时重置页码
const searchText = ref('')
const filterType = ref('')
const filterStatus = ref('')

watch([searchText, filterType, filterStatus], () => {
  currentPage.value = 1
})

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

  if (searchText.value) {
    const keyword = searchText.value.toLowerCase()
    result = result.filter(item =>
      (item.code && item.code.toLowerCase().includes(keyword)) ||
      (item.name && item.name.toLowerCase().includes(keyword))
    )
  }

  if (filterType.value) {
    result = result.filter(item => item.assetType === filterType.value)
  }

  if (filterStatus.value) {
    result = result.filter(item => item.status === filterStatus.value)
  }

  return result
})

// 分页后的数据
const pagedAssets = computed(() => {
  const start = (currentPage.value - 1) * pageSize.value
  return filteredAssets.value.slice(start, start + pageSize.value)
})

function handleCheckboxChange() {
  const records = tableRef.value?.getCheckboxRecords() || []
  selectedRows.value = records.filter(r => SPLITABLE_TYPES.includes(r.assetType))
}

function clearSelection() {
  tableRef.value?.clearCheckboxRow()
  tableRef.value?.clearCheckboxReserve()
  selectedRows.value = []
}

function handleMergeSelected() {
  if (selectedRows.value.length < 2) return
  emit('merge', selectedRows.value)
}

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
    case 'split':
      emit('split', row)
      break
    case 'lineage':
      emit('lineage', row)
      break
  }
}

function handleCellClick({ row }) {
  emit('row-click', row)
}

// 全屏切换
const isFullscreen = ref(false)

function toggleFullscreen() {
  const el = tableRef.value?.$el?.closest('.asset-table-container') || tableRef.value?.$el?.parentElement
  if (!el) return

  if (!document.fullscreenElement) {
    el.requestFullscreen().then(() => {
      isFullscreen.value = true
      el.style.background = getComputedStyle(document.documentElement).getPropertyValue('--bg-card').trim()
      el.style.padding = '16px'
      el.style.overflow = 'auto'
    }).catch(() => {})
  } else {
    document.exitFullscreen().then(() => {
      isFullscreen.value = false
    }).catch(() => {})
  }
}

// 监听 ESC 退出全屏
if (typeof document !== 'undefined') {
  document.addEventListener('fullscreenchange', () => {
    if (!document.fullscreenElement) {
      isFullscreen.value = false
    }
  })
}

// 绑定工具栏
nextTick(() => {
  if (tableRef.value && toolbarRef.value) {
    tableRef.value.connect(toolbarRef.value)
  }
})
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

  .multi-select-bar {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 8px 16px;
    background: var(--el-color-primary-light-9);
    border-bottom: 1px solid var(--el-color-primary-light-7);
    flex-shrink: 0;

    .selected-count {
      font-size: 13px;
      color: var(--el-color-primary);
      font-weight: 500;
    }
  }

  .table-toolbar {
    padding: 0 8px;
    background: var(--bg-card);
    border-bottom: 1px solid var(--border-base);
    flex-shrink: 0;
  }

  .table-wrapper {
    flex: 1;
    overflow: auto;
    min-height: 0;
  }

  .pagination-wrapper {
    display: flex;
    justify-content: flex-end;
    padding: 8px 16px;
    background: var(--bg-card);
    border-top: 1px solid var(--border-base);
    flex-shrink: 0;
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
