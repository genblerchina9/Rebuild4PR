<template>
  <div class="contract-table">
    <!-- 操作按钮 -->
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          type="primary"
          plain
          :icon="Plus"
          @click="emit('add')"
          v-hasPermi="['merchant:contract:add']"
        >{{ t('merchant.contract.addContract') }}</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="success"
          plain
          :icon="DocumentAdd"
          @click="emit('create-from-intention')"
          v-hasPermi="['merchant:contract:add']"
        >{{ t('merchant.contract.createFromIntention') }}</el-button>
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
      <el-table-column :label="t('merchant.contract.contractNo')" prop="contractNo" min-width="160" sortable show-overflow-tooltip />
      <el-table-column :label="t('merchant.contract.contractType')" prop="contractType" width="80" align="center">
        <template #default="{ row }">
          <el-tag :type="getContractTypeTagType(row.contractType)" size="small">
            {{ getContractTypeLabel(row.contractType) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.contract.manualContractNo')" prop="manualContractNo" min-width="140" sortable show-overflow-tooltip>
        <template #default="{ row }">
          {{ row.manualContractNo || '-' }}
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.contract.merchantName')" prop="merchantName" min-width="140" sortable show-overflow-tooltip />
      <el-table-column label="资产类型" prop="assetType" width="90" align="center">
        <template #default="{ row }">
          <el-tag v-if="row.assetType" size="small">{{ assetTypeLabel(row.assetType) }}</el-tag>
          <el-tag v-else size="small" type="info">资产</el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.contract.shopName')" prop="assetName" min-width="140" sortable show-overflow-tooltip>
        <template #default="{ row }">
          <span v-if="row.assetName">
            {{ row.assetName }}
            <el-tag v-if="getExtraCount(row.assetIdStr, row.assetId) > 0" size="small" type="info" style="margin-left: 4px;">
              +{{ getExtraCount(row.assetIdStr, row.assetId) }}
            </el-tag>
          </span>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.contract.leaseArea')" prop="leaseArea" width="110" align="right" sortable>
        <template #default="{ row }">
          {{ row.leaseArea ? `${row.leaseArea} ㎡` : '-' }}
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.contract.brandName')" prop="brandName" width="130" sortable show-overflow-tooltip>
        <template #default="{ row }">
          <span v-if="row.brandName">
            {{ row.brandName }}
            <el-tag v-if="getExtraCount(row.brandIdStr, row.brandId) > 0" size="small" type="info" style="margin-left: 4px;">
              +{{ getExtraCount(row.brandIdStr, row.brandId) }}
            </el-tag>
          </span>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.contract.standardRent')" prop="standardRent" width="120" align="right" sortable>
        <template #default="{ row }">
          {{ row.standardRent ? `${row.standardRent} ${t('merchant.contract.unitYuan')}` : '-' }}
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.contract.contractPeriod')" min-width="200" align="center">
        <template #default="{ row }">
          <span v-if="row.contractStart && row.contractEnd">
            {{ row.contractStart }} {{ t('merchant.contract.periodTo') }} {{ row.contractEnd }}
          </span>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.contract.contractVersion')" prop="version" width="70" align="center">
        <template #default="{ row }">
          <span v-if="row.version && row.version > 1">v{{ row.version }}</span>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.contract.contractStatus')" prop="contractStatus" width="100" align="center" sortable>
        <template #default="{ row }">
          <el-tag :type="getStatusType(row.contractStatus)" size="small">
            {{ getStatusLabel(row.contractStatus) }}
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
                <Icon name="MoreVertical" :size="14" />
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="edit" v-if="canEdit(row)">
                    <Icon name="Pencil" :size="14" style="margin-right: 6px;" />
                    {{ t('common.edit') }}
                  </el-dropdown-item>
                  <el-dropdown-item command="renew" v-if="canRenew(row)" divided>
                    <Icon name="RefreshCw" :size="14" style="margin-right: 6px;" />
                    {{ t('merchant.contract.renew') }}
                  </el-dropdown-item>
                  <el-dropdown-item command="amend" v-if="canAmend(row)">
                    <Icon name="FileEdit" :size="14" style="margin-right: 6px;" />
                    {{ t('merchant.contract.amend') }}
                  </el-dropdown-item>
                  <el-dropdown-item command="history" v-if="canViewHistory(row)">
                    <Icon name="Clock" :size="14" style="margin-right: 6px;" />
                    {{ t('merchant.contract.history') }}
                  </el-dropdown-item>
                  <el-dropdown-item command="terminate" v-if="canTerminate(row) && hasAnyPermission(['merchant:contract:terminate'])">
                    <Icon name="CircleSlash" :size="14" style="margin-right: 6px; color: var(--el-color-danger);" />
                    {{ t('merchant.termination.initTermination') }}
                  </el-dropdown-item>
                  <el-dropdown-item command="delete" v-if="canDelete(row)" divided>
                    <Icon name="Trash2" :size="14" style="margin-right: 6px; color: var(--el-color-danger);" />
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
import { Plus, DocumentAdd } from '@element-plus/icons-vue'
import { hasAnyPermission } from '@/utils/auth'

const { t } = useI18n()

const props = defineProps({
  tableData: { type: Array, default: () => [] },
  loading: { type: Boolean, default: false },
  total: { type: Number, default: 0 }
})

const emit = defineEmits(['add', 'view', 'edit', 'delete', 'page-change', 'create-from-intention', 'renew', 'amend', 'terminate', 'history'])

const currentPage = ref(1)
const pageSize = ref(20)

const getStatusType = (status) => {
  const map = { DRAFT: 'info', PENDING: 'warning', ACTIVE: 'success', PENDING_EFFECTIVE: 'warning', EXPIRED: 'info', TERMINATED: 'danger', ARCHIVED: 'info' }
  return map[status] || 'info'
}

const getStatusLabel = (status) => {
  const map = {
    DRAFT: t('merchant.contract.statusDraft'),
    PENDING: t('merchant.contract.statusPending'),
    ACTIVE: t('merchant.contract.statusActive'),
    PENDING_EFFECTIVE: t('merchant.contract.statusPendingEffective'),
    EXPIRED: t('merchant.contract.statusExpired'),
    TERMINATED: t('merchant.contract.statusTerminated'),
    ARCHIVED: t('merchant.contract.statusArchived')
  }
  return map[status] || t('common.unknown')
}

const getContractTypeLabel = (type) => {
  if (type === 'RENEWAL') return t('merchant.contract.typeRenewal')
  return t('merchant.contract.typeNew')
}

const assetTypeLabel = (type) => {
  const map = { SHOP: '铺位', OFFICE_SPACE: '写字间', ADVERTISING: '广告位', WAREHOUSE: '仓库', PARKING: '车位', SHARED_SPACE: '共享空间' }
  return map[type] || type || '铺位'
}

const getContractTypeTagType = (type) => {
  return type === 'RENEWAL' ? 'warning' : 'info'
}

// 是否可以编辑：仅草稿状态
const canEdit = (row) => {
  return row.contractStatus === 'DRAFT' && hasAnyPermission(['merchant:contract:edit'])
}

// 是否可以续签：生效中或已到期
const canRenew = (row) => {
  return ['ACTIVE', 'EXPIRED'].includes(row.contractStatus) && hasAnyPermission(['merchant:contract:renew'])
}

// 是否可以变更：仅生效中
const canAmend = (row) => {
  return row.contractStatus === 'ACTIVE' && hasAnyPermission(['merchant:contract:change'])
}

// 是否可以终止：仅生效中
const canTerminate = (row) => {
  return row.contractStatus === 'ACTIVE' && hasAnyPermission(['merchant:contract:terminate'])
}

// 是否可以查看历史：有版本号大于1 或 续签合同 或 已归档
const canViewHistory = (row) => {
  return ['ACTIVE', 'PENDING_EFFECTIVE', 'ARCHIVED', 'EXPIRED'].includes(row.contractStatus) && hasAnyPermission(['merchant:contract:query'])
}

// 判断合同是否可以删除：未生效（草稿、审批中）且有删除权限
const canDelete = (row) => {
  // 只有草稿和审批中状态可以删除
  if (!['DRAFT', 'PENDING'].includes(row.contractStatus)) return false
  // 检查删除权限
  return hasAnyPermission(['merchant:contract:delete'])
}

// 计算多选字段中额外项数（除主ID外的其他ID数量）
const getExtraCount = (idStr, primaryId) => {
  if (!idStr) return 0
  const ids = idStr.split(',').filter(Boolean)
  return ids.length > 1 ? ids.length - 1 : 0
}

const handleCommand = (cmd, row) => {
  if (cmd === 'edit') {
    emit('edit', row)
  } else if (cmd === 'delete') {
    emit('delete', row)
  } else if (cmd === 'renew') {
    emit('renew', row)
  } else if (cmd === 'amend') {
    emit('amend', row)
  } else if (cmd === 'history') {
    emit('history', row)
  } else if (cmd === 'terminate') {
    emit('terminate', row)
  }
}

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
