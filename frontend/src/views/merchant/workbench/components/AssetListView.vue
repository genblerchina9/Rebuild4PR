<template>
  <div class="asset-list-view">
    <el-table
      ref="tableRef"
      :data="assets"
      highlight-current-row
      stripe
      border
      :height="tableHeight"
      @row-click="handleRowClick"
      @row-contextmenu="handleRowContextMenu"
    >
      <el-table-column
        prop="name"
        :label="t('merchant.workbench.colName')"
        min-width="120"
        show-overflow-tooltip
      >
        <template #default="{ row }">
          <span class="asset-name-link">{{ row.name }}</span>
        </template>
      </el-table-column>
      <el-table-column
        prop="code"
        :label="t('merchant.workbench.colCode')"
        min-width="120"
        show-overflow-tooltip
      />
      <el-table-column
        prop="area"
        :label="t('merchant.workbench.colArea')"
        width="100"
        align="right"
      >
        <template #default="{ row }">
          {{ row.area ? `${row.area}` : '-' }}
        </template>
      </el-table-column>
      <el-table-column
        prop="businessTypeName"
        :label="t('merchant.workbench.colBusinessType')"
        width="100"
        align="center"
      >
        <template #default="{ row }">
          {{ row.businessTypeName || '-' }}
        </template>
      </el-table-column>
      <el-table-column
        prop="merchantName"
        :label="t('merchant.workbench.colMerchant')"
        min-width="120"
        show-overflow-tooltip
      >
        <template #default="{ row }">
          {{ row.merchantName || '-' }}
        </template>
      </el-table-column>
      <el-table-column
        prop="brandName"
        :label="t('merchant.workbench.colBrand')"
        min-width="100"
        show-overflow-tooltip
      >
        <template #default="{ row }">
          {{ row.brandName || '-' }}
        </template>
      </el-table-column>
      <el-table-column
        prop="status"
        :label="t('merchant.workbench.colStatus')"
        width="100"
        align="center"
      >
        <template #default="{ row }">
          <el-tag :type="getStatusTagType(row.status)" size="small">
            {{ getStatusLabel(row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column
        prop="progressStatus"
        :label="t('merchant.workbench.colProgressStatus')"
        width="100"
        align="center"
      >
        <template #default="{ row }">
          <el-tag :type="getProgressTagType(row.progressStatus)" size="small">
            {{ getProgressLabel(row.progressStatus) }}
          </el-tag>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup>
import { ref, computed, watch, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'

const props = defineProps({
  assets: {
    type: Array,
    default: () => []
  },
  selectedAssetId: {
    type: [String, Number],
    default: null
  }
})

const emit = defineEmits(['select', 'contextmenu'])
const { t } = useI18n()
const tableRef = ref(null)

const tableHeight = computed(() => '100%')

// 铺位状态 Tag 映射
function getStatusTagType(status) {
  const map = {
    RENTED: 'success',
    OPERATING: 'success',
    AVAILABLE: 'primary',
    RESERVED: 'warning',
    MAINTENANCE: 'danger',
    PENDING_EXIT: 'warning'
  }
  return map[status] || 'info'
}

function getStatusLabel(status) {
  const map = {
    RENTED: t('merchant.workbench.statusRented'),
    AVAILABLE: t('merchant.workbench.statusAvailable'),
    RESERVED: t('merchant.workbench.statusReserved'),
    MAINTENANCE: t('merchant.workbench.statusMaintenance'),
    OPERATING: t('merchant.workbench.statusOperating'),
    PENDING_EXIT: t('merchant.workbench.statusPendingExit')
  }
  return map[status] || status || '-'
}

// 招商进度 Tag 映射
function getProgressTagType(status) {
  const map = {
    ENTERED: 'success',
    RENOVATING: '',
    SIGNED: '',
    ACTIVE: 'warning',
    NEGOTIATING: 'warning',
    RESERVED: 'info',
    MAINTENANCE: 'danger',
    PENDING_EXIT: 'warning',
    VACANT: 'info'
  }
  return map[status] ?? 'info'
}

function getProgressLabel(status) {
  const map = {
    ENTERED: t('merchant.workbench.progressEntered'),
    RENOVATING: t('merchant.workbench.progressRenovating'),
    SIGNED: t('merchant.workbench.progressSigned'),
    ACTIVE: t('merchant.workbench.progressActive'),
    NEGOTIATING: t('merchant.workbench.progressNegotiating'),
    RESERVED: t('merchant.workbench.statusReserved'),
    MAINTENANCE: t('merchant.workbench.statusMaintenance'),
    PENDING_EXIT: t('merchant.workbench.statusPendingExit'),
    VACANT: t('merchant.workbench.progressVacant')
  }
  return map[status] || status || '-'
}

// 行点击 → 选中铺位
function handleRowClick(row) {
  emit('select', row)
}

// 右键菜单
function handleRowContextMenu(row, column, event) {
  event.preventDefault()
  emit('select', row)
  emit('contextmenu', event)
}

// 选中行高亮同步
watch(() => props.selectedAssetId, (newId) => {
  nextTick(() => {
    if (!tableRef.value) return
    if (newId) {
      const row = props.assets.find(a => String(a.id) === String(newId))
      if (row) {
        tableRef.value.setCurrentRow(row)
      }
    } else {
      tableRef.value.setCurrentRow(null)
    }
  })
}, { immediate: true })
</script>

<style scoped lang="scss">
.asset-list-view {
  width: 100%;
  height: 100%;
  padding: 0;

  .asset-name-link {
    color: var(--primary);
    cursor: pointer;

    &:hover {
      text-decoration: underline;
    }
  }
}
</style>
