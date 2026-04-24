<template>
  <div class="fee-entry-page page-container">
    <!-- 页面标题 -->
    <div class="page-header">
      <h3 class="page-title">{{ t('merchant.feeEntry.title') }}</h3>
    </div>

    <!-- 筛选区 -->
    <div class="filter-section">
      <el-form :inline="true" :model="queryParams" size="default">
        <el-form-item :label="t('merchant.feeEntry.contractNo')">
          <el-input
            v-model="queryParams.contractNo"
            :placeholder="t('common.inputPlaceholder')"
            clearable
            style="width: 160px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item :label="t('merchant.feeEntry.merchantName')">
          <el-input
            v-model="queryParams.merchantName"
            :placeholder="t('common.inputPlaceholder')"
            clearable
            style="width: 160px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item :label="t('merchant.feeEntry.yearMonth')">
          <el-date-picker
            v-model="queryParams.yearMonth"
            type="month"
            :placeholder="t('common.selectPlaceholder')"
            value-format="YYYY-MM"
            style="width: 140px"
            :teleported="false"
          />
        </el-form-item>
        <el-form-item :label="t('merchant.feeEntry.feeSource')">
          <el-select
            v-model="queryParams.feeSource"
            :placeholder="t('common.selectPlaceholder')"
            clearable
            :teleported="false"
            style="width: 120px"
          >
            <el-option :label="t('merchant.feeEntry.feeSourceManual')" value="MANUAL" />
            <el-option :label="t('merchant.feeEntry.feeSourceImported')" value="IMPORTED" />
            <el-option :label="t('merchant.feeEntry.feeSourceRenovation')" value="RENOVATION" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('merchant.feeEntry.statusFilter')">
          <el-select
            v-model="queryParams.status"
            :placeholder="t('common.selectPlaceholder')"
            clearable
            :teleported="false"
            style="width: 120px"
          >
            <el-option :label="t('merchant.feeEntry.statusDraft')" value="DRAFT" />
            <el-option :label="t('merchant.feeEntry.statusConfirmed')" value="CONFIRMED" />
            <el-option :label="t('merchant.feeEntry.statusPending')" value="PENDING" />
            <el-option :label="t('merchant.feeEntry.statusPartial')" value="PARTIAL" />
            <el-option :label="t('merchant.feeEntry.statusPaid')" value="PAID" />
            <el-option :label="t('merchant.feeEntry.statusOverdue')" value="OVERDUE" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">
            <Icon name="Search" :size="14" />
            {{ t('common.search') }}
          </el-button>
          <el-button @click="handleReset">
            <Icon name="RefreshCcw" :size="14" />
            {{ t('common.reset') }}
          </el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- 工具栏 -->
    <div class="toolbar-section">
      <el-button type="primary" @click="handleAddFee">
        <Icon name="Plus" :size="14" />
        {{ t('merchant.feeEntry.addFee') }}
      </el-button>
      <el-button @click="handleExcelImport">
        <Icon name="Upload" :size="14" />
        {{ t('merchant.feeEntry.excelImport') }}
      </el-button>
      <el-button
        type="success"
        :disabled="!hasDraftSelection"
        @click="handleConfirmFees"
      >
        <Icon name="CheckCircle" :size="14" />
        {{ t('merchant.feeEntry.confirmFee') }}
      </el-button>
      <el-button
        :disabled="!hasConfirmedUnlinkedSelection"
        @click="handleLinkToBill"
      >
        <Icon name="Link" :size="14" />
        {{ t('merchant.feeEntry.linkToBill') }}
      </el-button>
      <el-button
        :disabled="!hasConfirmedUnlinkedSelection"
        @click="handleGenerateBill"
      >
        <Icon name="FileText" :size="14" />
        {{ t('merchant.feeEntry.generateBill') }}
      </el-button>
      <el-button
        type="danger"
        :disabled="!hasDraftUnlinkedSelection"
        @click="handleBatchDelete"
      >
        <Icon name="Trash2" :size="14" />
        {{ t('merchant.feeEntry.batchDelete') }}
      </el-button>
    </div>

    <!-- 费用表格 -->
    <div class="table-container" v-loading="loading">
      <el-table
        ref="tableRef"
        :data="tableData"
        border
        stripe
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="50" align="center" />
        <el-table-column :label="t('merchant.feeEntry.contractNo')" prop="contractNo" min-width="140" />
        <el-table-column :label="t('merchant.feeEntry.merchantName')" prop="merchantName" min-width="120" />
        <el-table-column :label="t('merchant.feeEntry.yearMonth')" prop="yearMonth" width="100" align="center" />
        <el-table-column :label="t('merchant.feeEntry.feeItemName')" prop="feeItemName" min-width="100" />
        <el-table-column :label="t('merchant.feeEntry.feeType')" prop="feeType" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="getFeeTypeTag(row.feeType)" size="small">
              {{ getFeeTypeLabel(row.feeType) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column :label="t('merchant.feeEntry.feeSource')" prop="feeSource" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="getFeeSourceTag(row.feeSource)" size="small">
              {{ getFeeSourceLabel(row.feeSource) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column :label="t('merchant.feeEntry.amount')" prop="actualAmount" width="120" align="right">
          <template #default="{ row }">
            <span class="amount">{{ formatMoney(row.actualAmount) }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('merchant.feeEntry.statusFilter')" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="getStatusTag(row.status)" size="small">
              {{ getStatusLabel(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column :label="t('merchant.contract.monthlyFee.commissionSettled')" width="100" align="center">
          <template #default="{ row }">
            <template v-if="row.rentCalcType && row.rentCalcType !== 'FIXED'">
              <el-tag
                :type="row.commissionSettled ? 'success' : 'warning'"
                size="small"
              >
                {{ row.commissionSettled
                   ? t('merchant.contract.monthlyFee.commissionSettled')
                   : t('merchant.contract.monthlyFee.commissionPending') }}
              </el-tag>
            </template>
            <span v-else class="text-muted">-</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('merchant.feeEntry.isRefundable')" width="90" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.isRefundable === 1" type="success" size="small">
              {{ t('merchant.feeEntry.refundable') }}
            </el-tag>
            <span v-else class="text-muted">-</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('merchant.feeEntry.refundFee')" width="90" align="center">
          <template #default="{ row }">
            <template v-if="row.isRefundable === 1">
              <el-tag
                v-if="row.refundStatus === 'REFUNDED'"
                type="success"
                size="small"
              >
                {{ t('merchant.feeEntry.refundStatusRefunded') }}
              </el-tag>
              <el-tag
                v-else-if="row.refundStatus === 'PENDING_REFUND'"
                type="warning"
                size="small"
              >
                {{ t('merchant.feeEntry.refundStatusPending') }}
              </el-tag>
              <span v-else class="text-muted">-</span>
            </template>
            <span v-else class="text-muted">-</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('merchant.feeEntry.linkedBill')" width="100" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.paymentPlanId" type="success" size="small">
              {{ t('merchant.feeEntry.linked') }}
            </el-tag>
            <el-tag v-else type="info" size="small">
              {{ t('merchant.feeEntry.unlinked') }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column :label="t('merchant.feeEntry.createTime')" prop="createTime" width="160" align="center" />
        <el-table-column :label="t('merchant.feeEntry.operation')" width="120" align="center" fixed="right">
          <template #default="{ row }">
            <div class="op-cell">
              <el-button
                v-if="row.status === 'DRAFT' && !row.paymentPlanId"
                link
                type="primary"
                size="small"
                @click="handleEditFee(row)"
              >
                {{ t('common.edit') }}
              </el-button>
              <el-button
                v-else
                link
                type="primary"
                size="small"
                @click="handleViewFee(row)"
              >
                {{ t('common.detail') }}
              </el-button>
              <el-dropdown trigger="click" @command="(cmd) => handleFeeCommand(cmd, row)">
                <el-button link type="info" size="small" class="op-more">
                  <Icon name="MoreVertical" :size="14" />
                </el-button>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item
                      v-if="row.status === 'DRAFT' && !row.paymentPlanId"
                      command="delete"
                    >
                      <Icon name="Trash2" :size="14" style="margin-right: 6px; color: var(--danger);" />
                      {{ t('common.delete') }}
                    </el-dropdown-item>
                    <el-dropdown-item
                      v-if="row.isRefundable === 1 && row.status === 'PAID' && (!row.refundStatus || row.refundStatus === 'NONE')"
                      command="refund"
                    >
                      <Icon name="RotateCcw" :size="14" style="margin-right: 6px; color: var(--warning);" />
                      {{ t('merchant.feeEntry.refundFee') }}
                    </el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 分页 -->
    <el-pagination
      v-model:current-page="queryParams.page"
      v-model:page-size="queryParams.size"
      :total="total"
      :page-sizes="[10, 20, 50, 100]"
      layout="total, sizes, prev, pager, next, jumper"
      @size-change="loadData"
      @current-change="loadData"
      style="margin-top: 16px; justify-content: flex-end"
    />

    <!-- 费用录入弹窗 -->
    <FeeEntryFormDialog
      v-model:visible="formDialogVisible"
      :fee-data="currentFee"
      @success="handleFormSuccess"
    />

    <!-- Excel导入弹窗 -->
    <ImportFeeDialog
      v-model:visible="importDialogVisible"
      @success="handleFormSuccess"
    />

    <!-- 导入账单弹窗 -->
    <LinkToBillDialog
      v-model:visible="linkDialogVisible"
      :selected-fees="selectedConfirmedUnlinkedFees"
      @success="handleLinkSuccess"
    />

    <!-- 退还弹窗 -->
    <RefundDialog
      v-model:visible="refundDialogVisible"
      :fee-data="currentRefundFee"
      @success="handleRefundSuccess"
    />
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import { getManualFeePage, deleteManualFee, generateBillFromFees, confirmFees } from '@/api/merchant/contractMonthlyFee'
import FeeEntryFormDialog from './components/FeeEntryFormDialog.vue'
import LinkToBillDialog from './components/LinkToBillDialog.vue'
import RefundDialog from './components/RefundDialog.vue'
import ImportFeeDialog from '@/views/merchant/contract/components/dialogs/ImportFeeDialog.vue'

const { t } = useI18n()

const loading = ref(false)
const tableRef = ref()
const tableData = ref([])
const total = ref(0)
const selectedRows = ref([])

// 查询参数
const queryParams = reactive({
  page: 1,
  size: 20,
  contractNo: '',
  merchantName: '',
  yearMonth: '',
  feeSource: '',
  status: ''
})

// 弹窗状态
const formDialogVisible = ref(false)
const linkDialogVisible = ref(false)
const refundDialogVisible = ref(false)
const importDialogVisible = ref(false)
const currentFee = ref(null)
const currentRefundFee = ref(null)

// 选中行的计算属性
const hasDraftSelection = computed(() =>
  selectedRows.value.some(r => r.status === 'DRAFT')
)
const hasDraftUnlinkedSelection = computed(() =>
  selectedRows.value.some(r => r.status === 'DRAFT' && !r.paymentPlanId)
)
const selectedConfirmedUnlinkedFees = computed(() =>
  selectedRows.value.filter(r => r.status === 'CONFIRMED' && !r.paymentPlanId)
)
const hasConfirmedUnlinkedSelection = computed(() => selectedConfirmedUnlinkedFees.value.length > 0)

// 格式化金额
const formatMoney = (amount) => {
  if (amount === null || amount === undefined) return '-'
  return Number(amount).toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  })
}

// 费用来源标签
const getFeeSourceTag = (source) => {
  const map = { MANUAL: 'info', IMPORTED: 'warning', RENOVATION: 'success' }
  return map[source] || 'info'
}
const getFeeSourceLabel = (source) => {
  const map = {
    MANUAL: t('merchant.feeEntry.feeSourceManual'),
    IMPORTED: t('merchant.feeEntry.feeSourceImported'),
    RENOVATION: t('merchant.feeEntry.feeSourceRenovation')
  }
  return map[source] || source
}

// 费用类型标签
const getFeeTypeTag = (type) => {
  const map = { NORMAL: 'info', ADJUST: 'warning', REDUCE: 'danger', SUPPLEMENT: 'success' }
  return map[type] || 'info'
}
const getFeeTypeLabel = (type) => {
  const map = { NORMAL: '正常', ADJUST: '调整', REDUCE: '减免', SUPPLEMENT: '补录' }
  return map[type] || type
}

// 状态标签
const getStatusTag = (status) => {
  const map = {
    DRAFT: 'warning',
    CONFIRMED: '',
    PENDING: 'info',
    PARTIAL: 'warning',
    PAID: 'success',
    OVERDUE: 'danger'
  }
  return map[status] || 'info'
}
const getStatusLabel = (status) => {
  const map = {
    DRAFT: t('merchant.feeEntry.statusDraft'),
    CONFIRMED: t('merchant.feeEntry.statusConfirmed'),
    PENDING: t('merchant.feeEntry.statusPending'),
    PARTIAL: t('merchant.feeEntry.statusPartial'),
    PAID: t('merchant.feeEntry.statusPaid'),
    OVERDUE: t('merchant.feeEntry.statusOverdue')
  }
  return map[status] || status
}

// 加载数据
const loadData = async () => {
  loading.value = true
  try {
    const params = {
      page: queryParams.page,
      size: queryParams.size,
      contractNo: queryParams.contractNo || undefined,
      merchantName: queryParams.merchantName || undefined,
      yearMonth: queryParams.yearMonth || undefined,
      feeSource: queryParams.feeSource || undefined,
      status: queryParams.status || undefined
    }
    const res = await getManualFeePage(params)
    if (res.code === 200) {
      tableData.value = res.data?.records || []
      total.value = Number(res.data?.total) || 0
    }
  } catch (error) {
    console.error('Load manual fees failed:', error)
  } finally {
    loading.value = false
  }
}

// 搜索 / 重置
const handleSearch = () => {
  queryParams.page = 1
  loadData()
}
const handleReset = () => {
  queryParams.page = 1
  queryParams.size = 20
  queryParams.contractNo = ''
  queryParams.merchantName = ''
  queryParams.yearMonth = ''
  queryParams.feeSource = ''
  queryParams.status = ''
  loadData()
}

// 选择变更
const handleSelectionChange = (rows) => {
  selectedRows.value = rows
}

// 新增费用
const handleAddFee = () => {
  currentFee.value = null
  formDialogVisible.value = true
}

// 编辑费用
const handleEditFee = (row) => {
  currentFee.value = { ...row }
  formDialogVisible.value = true
}

// 查看详情（非草稿状态下的只读查看）
const handleViewFee = (row) => {
  currentFee.value = { ...row }
  formDialogVisible.value = true
}

// 操作列下拉命令
const handleFeeCommand = (command, row) => {
  switch (command) {
    case 'delete':
      handleDeleteFee(row)
      break
    case 'refund':
      handleRefundFee(row)
      break
  }
}

// 审核确认
const handleConfirmFees = async () => {
  const draftFees = selectedRows.value.filter(r => r.status === 'DRAFT')
  if (!draftFees.length) return
  try {
    await ElMessageBox.confirm(
      t('merchant.feeEntry.confirmFeeConfirm', { count: draftFees.length }),
      t('common.confirm'),
      { type: 'warning' }
    )
  } catch {
    return
  }
  try {
    const feeIds = draftFees.map(f => f.id)
    const res = await confirmFees(feeIds)
    if (res.code === 200) {
      ElMessage.success(t('merchant.feeEntry.confirmFeeSuccess', { count: res.data || draftFees.length }))
      loadData()
    } else {
      ElMessage.error(res.message || t('merchant.feeEntry.confirmFeeFailed'))
    }
  } catch (error) {
    ElMessage.error(t('merchant.feeEntry.confirmFeeFailed'))
  }
}

// 删除单条费用
const handleDeleteFee = async (row) => {
  if (row.status !== 'DRAFT') {
    ElMessage.warning(t('merchant.feeEntry.onlyDraftCanDelete'))
    return
  }
  try {
    await ElMessageBox.confirm(t('common.deleteConfirm'), t('common.confirm'), { type: 'warning' })
  } catch {
    return
  }
  try {
    const res = await deleteManualFee(row.id)
    if (res.code === 200) {
      ElMessage.success(t('merchant.feeEntry.deleteSuccess'))
      loadData()
    } else {
      ElMessage.error(res.message || t('merchant.feeEntry.deleteFailed'))
    }
  } catch (error) {
    ElMessage.error(t('merchant.feeEntry.deleteFailed'))
  }
}

// 批量删除
const handleBatchDelete = async () => {
  const fees = selectedRows.value.filter(r => r.status === 'DRAFT' && !r.paymentPlanId)
  if (!fees.length) return
  try {
    await ElMessageBox.confirm(
      t('merchant.feeEntry.deleteConfirm', { count: fees.length }),
      t('common.confirm'),
      { type: 'warning' }
    )
  } catch {
    return
  }
  try {
    let successCount = 0
    for (const fee of fees) {
      const res = await deleteManualFee(fee.id)
      if (res.code === 200) successCount++
    }
    ElMessage.success(t('merchant.feeEntry.deleteSuccess'))
    loadData()
  } catch (error) {
    ElMessage.error(t('merchant.feeEntry.deleteFailed'))
  }
}

// Excel导入
const handleExcelImport = () => {
  importDialogVisible.value = true
}

// 导入账单
const handleLinkToBill = () => {
  const fees = selectedConfirmedUnlinkedFees.value
  if (!fees.length) {
    ElMessage.warning(t('merchant.feeEntry.selectFeeFirst'))
    return
  }
  const contractIds = [...new Set(fees.map(f => f.contractId))]
  if (contractIds.length > 1) {
    ElMessage.warning(t('merchant.feeEntry.feesMustSameContract'))
    return
  }
  linkDialogVisible.value = true
}

// 生成账单
const handleGenerateBill = async () => {
  const fees = selectedConfirmedUnlinkedFees.value
  if (!fees.length) {
    ElMessage.warning(t('merchant.feeEntry.selectFeeFirst'))
    return
  }
  const contractIds = [...new Set(fees.map(f => f.contractId))]
  if (contractIds.length > 1) {
    ElMessage.warning(t('merchant.feeEntry.feesMustSameContract'))
    return
  }
  try {
    await ElMessageBox.confirm(
      t('merchant.feeEntry.generateBill') + '?',
      t('common.confirm'),
      { type: 'info' }
    )
  } catch {
    return
  }
  try {
    const feeIds = fees.map(f => f.id)
    const res = await generateBillFromFees({ feeIds })
    if (res.code === 200) {
      ElMessage.success(t('merchant.feeEntry.generateSuccess'))
      loadData()
    } else {
      ElMessage.error(res.message || t('merchant.feeEntry.generateFailed'))
    }
  } catch (error) {
    ElMessage.error(t('merchant.feeEntry.generateFailed'))
  }
}

// 退还费用
const handleRefundFee = (row) => {
  currentRefundFee.value = { ...row }
  refundDialogVisible.value = true
}

// 弹窗回调
const handleFormSuccess = () => {
  loadData()
}
const handleLinkSuccess = () => {
  loadData()
}
const handleRefundSuccess = () => {
  loadData()
}

onMounted(() => {
  loadData()
})
</script>

<style lang="scss" scoped>
.fee-entry-page {
  .page-header {
    margin-bottom: 16px;

    .page-title {
      font-size: 18px;
      font-weight: 600;
      color: var(--text-primary);
      margin: 0;
    }
  }

  .filter-section {
    padding: 16px;
    background: var(--bg-card);
    border: 1px solid var(--border-light);
    border-radius: 8px;
    margin-bottom: 16px;
  }

  .toolbar-section {
    padding: 12px 16px;
    background: var(--bg-card);
    border: 1px solid var(--border-light);
    border-radius: 8px;
    margin-bottom: 16px;
    display: flex;
    gap: 8px;
    flex-wrap: wrap;
  }

  .table-container {
    background: var(--bg-card);
    border: 1px solid var(--border-light);
    border-radius: 8px;

    .amount {
      font-weight: 500;
    }

    .text-muted {
      color: var(--text-secondary, #999);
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
</style>
