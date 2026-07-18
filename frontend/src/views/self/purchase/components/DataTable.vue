<template>
  <div class="purchase-table">
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain @click="emit('add')" v-hasPermi="['self:purchase:contract:create']">
          <Plus :size="14" />
          新增采购合同
        </el-button>
      </el-col>
    </el-row>

    <el-table
      v-loading="loading"
      :data="tableData"
      border
      stripe
      @row-click="(row) => emit('view', row)"
      style="cursor: pointer"
    >
      <el-table-column label="合同编号" prop="contractNo" min-width="150" sortable show-overflow-tooltip />
      <el-table-column label="手工编号" prop="manualNo" min-width="120" show-overflow-tooltip>
        <template #default="{ row }">{{ row.manualNo || '-' }}</template>
      </el-table-column>
      <el-table-column label="供应商" prop="supplierName" min-width="120" sortable show-overflow-tooltip />
      <el-table-column label="采购方式" prop="purchaseMode" width="90" align="center">
        <template #default="{ row }">
          <el-tag :type="getPurchaseModeTagType(row.purchaseMode)" size="small">
            {{ getPurchaseModeLabel(row.purchaseMode) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="合同期限" width="200" align="center">
        <template #default="{ row }">
          <span v-if="row.startDate && row.endDate">{{ row.startDate }} ~ {{ row.endDate }}</span>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column label="主品牌" prop="mainBrand" min-width="100" show-overflow-tooltip>
        <template #default="{ row }">{{ row.mainBrand || '-' }}</template>
      </el-table-column>
      <el-table-column label="资产" min-width="120" show-overflow-tooltip>
        <template #default="{ row }">
          <span v-if="parseShopNames(row.shopNames)">{{ parseShopNames(row.shopNames) }}</span>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column label="销售部门" prop="saleDeptName" min-width="110" show-overflow-tooltip>
        <template #default="{ row }">{{ row.saleDeptName || '-' }}</template>
      </el-table-column>
      <el-table-column label="状态" prop="status" width="90" align="center" sortable>
        <template #default="{ row }">
          <el-tag :type="getStatusType(row.status)" size="small">{{ getStatusLabel(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="创建时间" prop="createTime" width="170" align="center" sortable>
        <template #default="{ row }">{{ formatDate(row.createTime) }}</template>
      </el-table-column>
      <el-table-column label="操作" min-width="120" align="center" fixed="right">
        <template #default="{ row }">
          <div class="op-cell">
            <el-button link type="primary" size="small" @click.stop="emit('view', row)">查看</el-button>
            <el-dropdown trigger="click" @command="(cmd) => handleCommand(cmd, row)">
              <el-button link type="info" size="small" class="op-more" @click.stop>
                <MoreVertical :size="14" />
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="edit" v-if="canEdit(row) && checkPermi(['self:purchase:contract:edit'])">
                    <Pencil :size="14" style="margin-right: 6px;" />
                    编辑
                  </el-dropdown-item>
                  <el-dropdown-item command="submit" v-if="canSubmit(row) && checkPermi(['self:purchase:contract:submit'])" divided>
                    <Send :size="14" style="margin-right: 6px;" />
                    提交审批
                  </el-dropdown-item>
                  <el-dropdown-item command="withdraw" v-if="canWithdraw(row) && checkPermi(['self:purchase:contract:submit'])">
                    <Undo2 :size="14" style="margin-right: 6px;" />
                    撤回
                  </el-dropdown-item>
                  <el-dropdown-item command="cancel" v-if="canCancel(row) && checkPermi(['self:purchase:contract:edit'])">
                    <XCircle :size="14" style="margin-right: 6px;" />
                    取消
                  </el-dropdown-item>
                  <el-dropdown-item command="renew" v-if="canRenew(row) && checkPermi(['self:purchase:contract:create'])" divided>
                    <RefreshCw :size="14" style="margin-right: 6px;" />
                    续签
                  </el-dropdown-item>
                  <el-dropdown-item command="amend" v-if="canAmend(row) && checkPermi(['self:purchase:contract:create'])">
                    <FileEdit :size="14" style="margin-right: 6px;" />
                    变更
                  </el-dropdown-item>
                  <el-dropdown-item command="terminate" v-if="canTerminate(row) && checkPermi(['self:purchase:contract:terminate'])">
                    <CircleSlash :size="14" style="margin-right: 6px; color: var(--el-color-danger);" />
                    终止
                  </el-dropdown-item>
                  <el-dropdown-item command="history" v-if="canViewHistory(row)">
                    <Clock :size="14" style="margin-right: 6px;" />
                    历史
                  </el-dropdown-item>
                  <el-dropdown-item command="delete" v-if="canDelete(row) && checkPermi(['self:purchase:contract:delete'])" divided>
                    <Trash2 :size="14" style="margin-right: 6px; color: var(--el-color-danger);" />
                    删除
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
        </template>
      </el-table-column>
    </el-table>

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
import { checkPermi } from '@/directives/hasPermi'

const props = defineProps({
  tableData: { type: Array, default: () => [] },
  loading: { type: Boolean, default: false },
  total: { type: Number, default: 0 }
})

const emit = defineEmits(['add', 'view', 'edit', 'delete', 'submit', 'cancel', 'withdraw', 'page-change', 'renew', 'amend', 'terminate', 'history'])

const currentPage = ref(1)
const pageSize = ref(20)

const getStatusType = (status) => {
  const map = { DRAFT: 'info', PENDING: 'warning', ACTIVE: 'success', REJECTED: 'danger', TERMINATED: 'danger', EXPIRED: 'danger', CANCELLED: 'info' }
  return map[status] || 'info'
}

const getStatusLabel = (status) => {
  const map = { DRAFT: '草稿', PENDING: '审批中', ACTIVE: '已生效', REJECTED: '已驳回', TERMINATED: '已终止', EXPIRED: '已到期', CANCELLED: '已取消' }
  return map[status] || status || '-'
}

const getPurchaseModeLabel = (mode) => {
  const map = { DIRECT: '直采', BUYOUT: '买断', CONSIGNMENT: '代销' }
  return map[mode] || mode || '-'
}

const getPurchaseModeTagType = (mode) => {
  const map = { DIRECT: 'primary', BUYOUT: 'success', CONSIGNMENT: 'warning' }
  return map[mode] || 'info'
}

const canEdit = (row) => row.status === 'DRAFT'
const canSubmit = (row) => row.status === 'DRAFT'
const canWithdraw = (row) => row.status === 'PENDING'
const canCancel = (row) => row.status === 'DRAFT' || row.status === 'PENDING'
const canDelete = (row) => row.status === 'DRAFT'
const canRenew = (row) => ['ACTIVE', 'EXPIRED'].includes(row.status)
const canAmend = (row) => row.status === 'ACTIVE'
const canTerminate = (row) => row.status === 'ACTIVE'
const canViewHistory = (row) => ['ACTIVE', 'EXPIRED', 'TERMINATED'].includes(row.status)

const handleCommand = (cmd, row) => {
  const map = { edit: 'edit', delete: 'delete', submit: 'submit', cancel: 'cancel', withdraw: 'withdraw', renew: 'renew', amend: 'amend', terminate: 'terminate', history: 'history' }
  const eventName = map[cmd]
  if (eventName) emit(eventName, row)
}

const parseShopNames = (val) => {
  if (!val) return ''
  if (Array.isArray(val)) return val.join(', ')
  if (typeof val === 'string' && val.startsWith('[')) {
    try { return JSON.parse(val).join(', ') } catch { return val }
  }
  return val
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
.mb8 { margin-bottom: 8px; margin-top: 8px; }
.pagination-container { display: flex; justify-content: flex-end; padding: 16px 0; }
.op-cell { display: inline-flex; align-items: center; gap: 8px; }
</style>
