<template>
  <div class="contract-table">
    <!-- 工具栏 -->
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          type="primary"
          plain
          @click="emit('add')"
          v-hasPermi="['joint:contract:add']"
        >
          <Plus :size="14" />
          {{ t('joint.contract.addContract') }}
        </el-button>
      </el-col>
    </el-row>

    <!-- 表格 -->
    <el-table
      v-loading="loading"
      :data="tableData"
      border
      stripe
      @row-click="(row) => emit('view', row)"
      style="cursor: pointer"
    >
      <el-table-column :label="t('joint.contract.contractNo')" prop="contractNo" min-width="150" sortable show-overflow-tooltip />
      <el-table-column :label="t('joint.contract.manualContractNo')" prop="manualNo" min-width="130" show-overflow-tooltip>
        <template #default="{ row }">
          {{ row.manualNo || '-' }}
        </template>
      </el-table-column>
      <el-table-column :label="t('joint.contract.contractType')" prop="contractType" width="80" align="center">
        <template #default="{ row }">
          <el-tag :type="getContractTypeTagType(row.contractType)" size="small">
            {{ getContractTypeLabel(row.contractType) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('joint.contract.merchantName')" prop="merchantName" min-width="120" sortable show-overflow-tooltip />
      <el-table-column :label="t('joint.contract.mainBrand')" prop="mainBrand" min-width="100" show-overflow-tooltip>
        <template #default="{ row }">
          {{ row.mainBrand || '-' }}
        </template>
      </el-table-column>
      <el-table-column label="资产" min-width="120" show-overflow-tooltip>
        <template #default="{ row }">
          <template v-if="row.shopNames">
            {{ row.shopNames }}
          </template>
          <template v-else-if="row.shopCodes">
            <span style="color: var(--text-secondary); font-size: 12px;">ID: {{ row.shopCodes }}</span>
          </template>
          <template v-else>-</template>
        </template>
      </el-table-column>
      <el-table-column label="销售部门" prop="salesDeptName" min-width="110" show-overflow-tooltip>
        <template #default="{ row }">{{ row.salesDeptName || '-' }}</template>
      </el-table-column>
      <el-table-column :label="t('joint.contract.settlementMode')" prop="settlementMode" width="110" align="center">
        <template #default="{ row }">
          <el-tag :type="getSettlementModeTagType(row.settlementMode)" size="small">
            {{ getSettlementModeLabel(row.settlementMode) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('joint.contract.contractPeriod')" width="200" align="center">
        <template #default="{ row }">
          <span v-if="row.startDate && row.endDate">
            {{ row.startDate }} ~ {{ row.endDate }}
          </span>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('joint.contract.contractStatus')" prop="status" width="100" align="center" sortable>
        <template #default="{ row }">
          <el-tag :type="getStatusType(row.status)" size="small">
            {{ getStatusLabel(row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('common.createTime')" prop="createTime" width="170" align="center" sortable>
        <template #default="{ row }">
          {{ formatDate(row.createTime) }}
        </template>
      </el-table-column>
      <el-table-column :label="t('common.operation')" width="120" align="center" fixed="right">
        <template #default="{ row }">
          <div class="op-cell">
            <el-button link type="primary" size="small" @click.stop="emit('view', row)">{{ t('common.view') }}</el-button>
            <el-dropdown trigger="click" @command="(cmd) => handleCommand(cmd, row)">
              <el-button link type="info" size="small" class="op-more" @click.stop>
                <MoreVertical :size="14" />
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="edit" v-if="canEdit(row) && checkPermi(['joint:contract:edit'])">
                    <Pencil :size="14" style="margin-right: 6px;" />
                    {{ t('common.edit') }}
                  </el-dropdown-item>
                  <el-dropdown-item command="submit" v-if="canSubmit(row) && checkPermi(['joint:contract:submit'])" divided>
                    <Send :size="14" style="margin-right: 6px;" />
                    {{ t('joint.contract.submitApproval') }}
                  </el-dropdown-item>
                  <el-dropdown-item command="withdraw" v-if="canWithdraw(row)">
                    <Undo2 :size="14" style="margin-right: 6px;" />
                    {{ t('joint.contract.withdrawApproval') }}
                  </el-dropdown-item>
                  <el-dropdown-item command="renew" v-if="canRenew(row) && checkPermi(['joint:contract:renew'])" divided>
                    <RefreshCw :size="14" style="margin-right: 6px;" />
                    {{ t('joint.contract.renew') }}
                  </el-dropdown-item>
                  <el-dropdown-item command="change" v-if="canChange(row) && checkPermi(['joint:contract:change'])">
                    <FileEdit :size="14" style="margin-right: 6px;" />
                    {{ t('joint.contract.change') }}
                  </el-dropdown-item>
                  <el-dropdown-item command="terminate" v-if="canTerminate(row) && checkPermi(['joint:contract:terminate'])">
                    <CircleSlash :size="14" style="margin-right: 6px; color: var(--el-color-danger);" />
                    {{ t('merchant.termination.initTermination') }}
                  </el-dropdown-item>
                  <el-dropdown-item command="delete" v-if="canDelete(row) && checkPermi(['joint:contract:delete'])" divided>
                    <Trash2 :size="14" style="margin-right: 6px; color: var(--el-color-danger);" />
                    {{ t('common.delete') }}
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页 -->
    <div class="pagination-container">
      <el-pagination
        v-model:current-page="currentPage"
        v-model:page-size="pageSize"
        :page-sizes="[10, 20, 50]"
        :total="total"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="handleSizeChange"
        @current-change="handleCurrentChange"
      />
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { hasAnyPermission } from '@/utils/auth'
import { checkPermi } from '@/directives/hasPermi'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()

const { t } = useI18n()

const props = defineProps({
  tableData: { type: Array, default: () => [] },
  loading: { type: Boolean, default: false },
  total: { type: Number, default: 0 }
})

const emit = defineEmits(['add', 'view', 'edit', 'delete', 'submit', 'withdraw', 'renew', 'change', 'terminate', 'page-change'])

const currentPage = ref(1)
const pageSize = ref(20)

// ==================== Status / Type helpers ====================

const getStatusType = (status) => {
  const map = {
    DRAFT: 'info',
    PENDING: 'warning',
    EFFECTIVE: 'success',
    EXPIRED: 'danger',
    TERMINATED: 'danger'
  }
  return map[status] || 'info'
}

const getStatusLabel = (status) => {
  const map = {
    DRAFT: t('joint.contract.statusDraft'),
    PENDING: t('joint.contract.statusPending'),
    EFFECTIVE: t('joint.contract.statusEffective'),
    EXPIRED: t('joint.contract.statusExpired'),
    TERMINATED: t('joint.contract.statusTerminated')
  }
  return map[status] || t('common.unknown')
}

const getContractTypeLabel = (type) => {
  const map = {
    NEW: t('joint.contract.typeNew'),
    RENEW: t('joint.contract.typeRenew'),
    CHANGE: t('joint.contract.typeChange')
  }
  return map[type] || '-'
}

const getContractTypeTagType = (type) => {
  const map = { NEW: 'info', RENEW: 'warning', CHANGE: 'warning' }
  return map[type] || 'info'
}

const getSettlementModeLabel = (mode) => {
  const map = {
    COMMISSION: t('joint.contract.modeCommission'),
    SALES_GUARANTEE: t('joint.contract.modeSalesGuarantee'),
    GROSS_PROFIT_GUARANTEE: t('joint.contract.modeGrossProfit')
  }
  return map[mode] || '-'
}

const getSettlementModeTagType = (mode) => {
  const map = {
    COMMISSION: 'primary',
    SALES_GUARANTEE: 'success',
    GROSS_PROFIT_GUARANTEE: 'warning'
  }
  return map[mode] || 'info'
}

// ==================== Permission checks ====================

const canEdit = (row) => {
  return row.status === 'DRAFT' && hasAnyPermission(['joint:contract:edit'])
}

const canSubmit = (row) => {
  return row.status === 'DRAFT' && hasAnyPermission(['joint:contract:submit'])
}

const canWithdraw = (row) => {
  return row.status === 'PENDING' && hasAnyPermission(['joint:contract:withdraw']) && row.createBy === userStore.username
}

const canRenew = (row) => {
  return ['EFFECTIVE', 'EXPIRED'].includes(row.status) && hasAnyPermission(['joint:contract:renew'])
}

const canChange = (row) => {
  return row.status === 'EFFECTIVE' && hasAnyPermission(['joint:contract:change'])
}

const canTerminate = (row) => {
  return row.status === 'EFFECTIVE' && hasAnyPermission(['joint:contract:terminate'])
}

const canDelete = (row) => {
  return row.status === 'DRAFT' && hasAnyPermission(['joint:contract:delete'])
}

// ==================== Command handler ====================

const handleCommand = (cmd, row) => {
  const commandMap = {
    edit: 'edit',
    delete: 'delete',
    submit: 'submit',
    withdraw: 'withdraw',
    renew: 'renew',
    change: 'change',
    terminate: 'terminate'
  }
  const eventName = commandMap[cmd]
  if (eventName) {
    emit(eventName, row)
  }
}

// ==================== Utilities ====================

const formatDate = (date) => {
  if (!date) return '-'
  return new Date(date).toLocaleString('zh-CN', { year: 'numeric', month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' })
}

const handleSizeChange = (val) => {
  pageSize.value = val
  currentPage.value = 1
  emit('page-change', { page: 1, size: val })
}

const handleCurrentChange = (val) => {
  currentPage.value = val
  emit('page-change', { page: val, size: pageSize.value })
}
</script>

<style scoped>
.mb8 {
  margin-bottom: 8px;
  margin-top: 8px;
}
.pagination-container {
  display: flex;
  justify-content: flex-end;
  padding: 16px 0;
}
.op-cell {
  display: inline-flex;
  align-items: center;
  gap: 8px;
}
</style>
