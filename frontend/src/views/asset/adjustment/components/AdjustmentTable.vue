<template>
  <div class="adjustment-table">
    <el-table
      ref="tableRef"
      :data="tableData"
      v-loading="loading"
      stripe
      border
      size="small"
      style="width: 100%"
      @selection-change="handleSelectionChange"
    >
      <el-table-column type="selection" width="40" />

      <el-table-column prop="orderNo" :label="t('asset.adjustment.orderNo')" width="160" show-overflow-tooltip />

      <el-table-column prop="adjustmentType" :label="t('asset.adjustment.adjustType')" width="90" align="center">
        <template #default="{ row }">
          <el-tag
            size="small"
            :type="row.adjustmentType === 'split' ? 'primary' : 'success'"
          >
            {{ row.adjustmentType === 'split' ? t('asset.adjustment.split') : t('asset.adjustment.merge') }}
          </el-tag>
        </template>
      </el-table-column>

      <el-table-column prop="sourceInfo" :label="t('asset.adjustment.sourceInfo')" min-width="140" show-overflow-tooltip />

      <el-table-column prop="effectiveDate" :label="t('asset.adjustment.effectiveDate')" width="120" />

      <el-table-column prop="reason" :label="t('asset.adjustment.reason')" min-width="120" show-overflow-tooltip />

      <el-table-column prop="status" :label="t('asset.adjustment.status')" width="90" align="center">
        <template #default="{ row }">
          <el-tag :type="statusTagType(row.status)" size="small">
            {{ statusLabel(row.status) }}
          </el-tag>
        </template>
      </el-table-column>

      <el-table-column prop="createTime" :label="t('asset.adjustment.createTime')" width="160" />

      <el-table-column prop="createBy" :label="t('asset.adjustment.createBy')" width="100" show-overflow-tooltip />

      <el-table-column :label="t('asset.adjustment.operation')" width="120" fixed="right" align="center">
        <template #default="{ row }">
          <div class="op-cell">
            <el-button link size="small" type="primary" @click="emit('view', row)">
              {{ t('asset.adjustment.view') }}
            </el-button>
            <el-dropdown trigger="click" @command="(cmd) => handleCommand(cmd, row)">
              <el-button link type="info" size="small" class="op-more" @click.stop>
                <Icon name="MoreVertical" :size="14" />
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item v-if="row.status === 'DRAFT'" command="edit">
                    <Icon name="Pencil" :size="14" style="margin-right: 6px;" />
                    {{ t('asset.adjustment.edit') }}
                  </el-dropdown-item>
                  <el-dropdown-item v-if="row.status === 'DRAFT' || row.status === 'PENDING'" command="approve">
                    <Icon name="CheckCircle" :size="14" style="margin-right: 6px;" />
                    {{ t('asset.adjustment.approve') }}
                  </el-dropdown-item>
                  <el-dropdown-item v-if="row.status === 'DRAFT' || row.status === 'PENDING'" command="reject">
                    <Icon name="XCircle" :size="14" style="margin-right: 6px;" />
                    {{ t('asset.adjustment.reject') }}
                  </el-dropdown-item>
                  <el-dropdown-item v-if="row.status === 'DRAFT' || row.status === 'PENDING'" command="cancel">
                    <Icon name="X" :size="14" style="margin-right: 6px;" />
                    {{ t('asset.adjustment.cancel') }}
                  </el-dropdown-item>
                  <el-dropdown-item v-if="row.status === 'DRAFT'" command="delete" divided>
                    <Icon name="Trash2" :size="14" style="margin-right: 6px; color: var(--el-color-danger);" />
                    {{ t('asset.adjustment.delete') }}
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
        </template>
      </el-table-column>

      <template #empty>
        <el-empty :description="t('asset.adjustment.noData')" :image-size="80" />
      </template>
    </el-table>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useI18n } from 'vue-i18n'
import Icon from '@/components/Icon/index.vue'

const { t } = useI18n()

const props = defineProps({
  tableData: {
    type: Array,
    default: () => []
  },
  loading: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits([
  'view', 'edit', 'delete',
  'approve', 'reject', 'cancel', 'selection-change'
])

const tableRef = ref(null)

function statusTagType(status) {
  const map = {
    DRAFT: 'info',
    PENDING: 'warning',
    APPROVED: 'success',
    EFFECTIVE: '',
    CANCELLED: 'danger'
  }
  return map[status] || 'info'
}

function statusLabel(status) {
  const map = {
    DRAFT: t('asset.adjustment.statusDraft'),
    PENDING: t('asset.adjustment.statusPending'),
    APPROVED: t('asset.adjustment.statusApproved'),
    EFFECTIVE: t('asset.adjustment.statusEffective'),
    CANCELLED: t('asset.adjustment.statusCancelled')
  }
  return map[status] || status
}

function handleCommand(cmd, row) {
  emit(cmd, row)
}

function handleSelectionChange(selection) {
  emit('selection-change', selection)
}

defineExpose({ tableRef })
</script>

<style scoped lang="scss">
.adjustment-table {
  width: 100%;

  .op-cell {
    display: inline-flex;
    align-items: center;
    gap: 8px;
  }

  .op-more {
    padding: 2px 4px !important;
  }
}
</style>
