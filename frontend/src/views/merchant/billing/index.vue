<template>
  <div class="billing-page app-container">
    <!-- 页面标题 -->
    <div class="page-header">
      <h3 class="page-title">{{ t('merchant.billing.title') }}</h3>
    </div>

    <!-- 搜索筛选区 -->
    <div class="filter-section">
      <el-form :inline="true" :model="queryParams" size="default">
        <el-form-item :label="t('merchant.billing.contractNo')">
          <el-input
            v-model="queryParams.contractNo"
            :placeholder="t('merchant.billing.searchPlaceholder')"
            clearable
            style="width: 160px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item :label="t('merchant.billing.merchantName')">
          <el-input
            v-model="queryParams.merchantName"
            :placeholder="t('merchant.billing.searchPlaceholder')"
            clearable
            style="width: 160px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item :label="t('common.status')">
          <el-select
            v-model="queryParams.status"
            :placeholder="t('common.selectPlaceholder')"
            clearable
            :teleported="false"
            style="width: 120px"
          >
            <el-option
              v-for="item in statusOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('merchant.billing.dateRangeLabel')">
          <el-date-picker
            v-model="queryParams.dateRange"
            type="daterange"
            :start-placeholder="t('common.startDate')"
            :end-placeholder="t('common.endDate')"
            value-format="YYYY-MM-DD"
            style="width: 240px"
            :teleported="false"
          />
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

    <!-- 全局汇总卡片 -->
    <el-row :gutter="16" class="summary-cards">
      <el-col :span="6">
        <div class="summary-card">
          <div class="summary-icon total">
            <Icon name="Receipt" :size="20" />
          </div>
          <div class="summary-content">
            <div class="summary-label">{{ t('merchant.billing.totalPlan') }}</div>
            <div class="summary-value">{{ formatMoney(summary.totalPlanAmount) }}</div>
          </div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="summary-card">
          <div class="summary-icon paid">
            <Icon name="CheckCircle" :size="20" />
          </div>
          <div class="summary-content">
            <div class="summary-label">{{ t('merchant.billing.totalPaid') }}</div>
            <div class="summary-value text-success">{{ formatMoney(summary.totalPaidAmount) }}</div>
          </div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="summary-card">
          <div class="summary-icon remaining">
            <Icon name="Clock" :size="20" />
          </div>
          <div class="summary-content">
            <div class="summary-label">{{ t('merchant.billing.remaining') }}</div>
            <div class="summary-value text-primary">{{ formatMoney(summary.remainingAmount) }}</div>
          </div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="summary-card">
          <div class="summary-icon overdue">
            <Icon name="AlertCircle" :size="20" />
          </div>
          <div class="summary-content">
            <div class="summary-label">{{ t('merchant.billing.totalOverdue') }}</div>
            <div class="summary-value text-danger">{{ formatMoney(summary.totalOverdueAmount) }}</div>
            <div class="summary-sub" v-if="summary.overdueCount > 0">
              {{ summary.overdueCount }} {{ t('merchant.billing.overdueCount') }}
            </div>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- 工具栏 -->
    <vxe-toolbar ref="toolbarRef" export print custom>
      <template #buttons>
        <el-button type="success" @click="manualGenerateVisible = true">
          <Icon name="FilePlus" :size="14" />
          {{ t('merchant.billing.manualGenerate') }}
        </el-button>
        <el-button type="primary" :loading="refreshingOverdue" @click="handleRefreshOverdue">
          <Icon name="RefreshCcw" :size="14" />
          {{ t('merchant.paymentPlan.refreshOverdue') }}
        </el-button>
      </template>
      <template #tools>
        <el-button circle :title="isFullscreen ? t('common.exitFullscreen') : t('common.fullscreen')" @click="toggleFullscreen">
          <Icon v-if="isFullscreen" name="Minimize" :size="14" />
          <Icon v-else name="Maximize" :size="14" />
        </el-button>
      </template>
    </vxe-toolbar>

    <!-- 账单表格 -->
    <div class="table-container" v-loading="loading">
      <vxe-table
        ref="tableRef"
        :data="tableData"
        :export-config="exportConfig"
        :print-config="{}"
        border
        stripe
        show-overflow="tooltip"
        :height="tableHeight"
        :row-class-name="getRowClassName"
      >
        <vxe-column type="seq" :title="t('common.seq')" width="60" align="center" />
        <vxe-column field="billNo" :title="t('merchant.billing.billNo')" min-width="150" align="center">
          <template #default="{ row }">
            <span v-if="row.billNo" class="bill-no">{{ row.billNo }}</span>
            <el-tag v-else type="info" size="small">{{ t('merchant.billing.planTag') }}</el-tag>
          </template>
        </vxe-column>
        <vxe-column field="contractNo" :title="t('merchant.billing.contractNo')" min-width="140" align="center" />
        <vxe-column field="merchantName" :title="t('merchant.billing.merchantName')" min-width="120" />
        <vxe-column field="assetName" :title="t('merchant.billing.assetName')" min-width="100" />
        <vxe-column field="periodNum" :title="t('merchant.billing.periodNum')" width="70" align="center" />
        <vxe-column :title="t('merchant.billing.periodRange')" min-width="160">
          <template #default="{ row }">
            <span>{{ row.periodStart }} ~ {{ row.periodEnd }}</span>
          </template>
        </vxe-column>
        <vxe-column field="billDate" :title="t('merchant.paymentPlan.billDate')" width="110" align="center" />
        <vxe-column field="dueDate" :title="t('merchant.billing.dueDate')" width="110" align="center">
          <template #default="{ row }">
            <span :class="{ 'text-danger': isOverdue(row) }">{{ row.dueDate }}</span>
          </template>
        </vxe-column>
        <vxe-column field="planAmount" :title="t('merchant.billing.planAmount')" width="120" align="right">
          <template #default="{ row }">
            <span class="amount">{{ formatMoney(row.planAmount) }}</span>
          </template>
        </vxe-column>
        <vxe-column field="paidAmount" :title="t('merchant.billing.paidAmount')" width="120" align="right">
          <template #default="{ row }">
            <span class="amount text-success">{{ formatMoney(row.paidAmount || 0) }}</span>
          </template>
        </vxe-column>
        <vxe-column field="lateFeeAmount" :title="t('merchant.billing.lateFee')" width="100" align="right">
          <template #default="{ row }">
            <span v-if="row.lateFeeAmount > 0" class="amount text-warning">
              {{ formatMoney(row.lateFeeAmount) }}
            </span>
            <span v-else class="amount">-</span>
          </template>
        </vxe-column>
        <vxe-column field="overdueDays" :title="t('merchant.billing.overdueDays')" width="90" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.overdueDays > 0" type="danger" size="small">
              {{ row.overdueDays }}{{ t('merchant.paymentPlan.days') }}
            </el-tag>
            <span v-else>-</span>
          </template>
        </vxe-column>
        <vxe-column field="status" :title="t('merchant.billing.status')" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)" size="small">
              {{ getStatusLabel(row.status) }}
            </el-tag>
          </template>
        </vxe-column>
        <vxe-column :title="t('merchant.billing.operation')" width="120" align="center" fixed="right">
          <template #default="{ row }">
            <div class="op-cell">
              <el-button link type="primary" size="small" @click="handleViewDetail(row)">
                {{ t('merchant.billing.viewDetail') }}
              </el-button>
              <el-dropdown trigger="click" @command="(cmd) => handleMoreCommand(cmd, row)">
                <el-button link type="info" size="small" class="op-more">
                  <Icon name="MoreVertical" :size="14" />
                </el-button>
                <template #dropdown>
                  <el-dropdown-menu>
                    <!-- 计划记录：生成账单 -->
                    <el-dropdown-item v-if="!row.billNo" command="generateBill">
                      <Icon name="FileText" :size="14" style="margin-right: 6px;" />
                      {{ t('merchant.billing.generateBill') }}
                    </el-dropdown-item>
                    <!-- 正式账单操作 -->
                    <template v-if="row.billNo">
                      <el-dropdown-item v-if="row.status === 'CONFIRMED' || row.status === 'PARTIAL'" command="pay">
                        <Icon name="DollarSign" :size="14" style="margin-right: 6px;" />
                        {{ t('merchant.paymentPlan.registerPay') }}
                      </el-dropdown-item>
                      <el-dropdown-item v-if="row.status === 'PENDING' || row.status === 'OVERDUE'" command="regenerate">
                        <Icon name="RefreshCw" :size="14" style="margin-right: 6px;" />
                        {{ t('merchant.billing.regenerateBill') }}
                      </el-dropdown-item>
                      <!-- 提交审批按钮：PENDING/OVERDUE 状态可用 -->
                      <el-dropdown-item v-if="row.status === 'PENDING' || row.status === 'OVERDUE'" command="submitApproval">
                        <Icon name="Send" :size="14" style="margin-right: 6px; color: var(--primary);" />
                        {{ t('merchant.billing.submitApproval') }}
                      </el-dropdown-item>
                      <!-- 查看审批进度：REVIEWING 状态可用 -->
                      <el-dropdown-item v-if="row.status === 'REVIEWING'" command="viewApproval">
                        <Icon name="GitBranch" :size="14" style="margin-right: 6px; color: var(--warning);" />
                        {{ t('merchant.billing.viewApprovalProgress') }}
                      </el-dropdown-item>
                      <el-dropdown-item v-if="row.status === 'OVERDUE'" command="collection" divided>
                        <Icon name="Bell" :size="14" style="margin-right: 6px; color: var(--danger);" />
                        催缴通知
                      </el-dropdown-item>
                    </template>
                    <el-dropdown-item command="print" :divided="!!row.billNo">
                      <Icon name="Printer" :size="14" style="margin-right: 6px;" />
                      {{ t('merchant.billing.printSingle') }}
                    </el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
            </div>
          </template>
        </vxe-column>
      </vxe-table>
    </div>

    <!-- 分页器 -->
    <vxe-pager
      v-model:current-page="queryParams.page"
      v-model:page-size="queryParams.size"
      :total="total"
      :page-sizes="[10, 20, 50, 100]"
      :layouts="['PrevPage', 'JumpNumber', 'NextPage', 'Sizes', 'Total']"
      @page-change="handlePageChange"
    />

    <!-- 收款弹窗 -->
    <PaymentDialog
      v-model:visible="payDialogVisible"
      :plan="currentPlan"
      @success="handlePaySuccess"
    />

    <!-- 手动生成账单对话框 -->
    <ManualBillGenerateDialog
      v-model:visible="manualGenerateVisible"
      @success="handleManualGenerateSuccess"
    />

    <!-- 催缴通知单打印预览 -->
    <PrintPreviewDialog
      v-model:visible="collectionPrintVisible"
      title="催缴通知单"
    >
      <HiprintRenderer
        v-if="collectionPrintVisible && collectionBills.length > 0 && collectionPrint.hasCustomTemplate.value"
        :template-json="collectionPrint.customTemplate.value"
        :print-data="collectionPrintData"
      />
      <CollectionNoticePrintTemplate
        v-else-if="collectionPrintVisible && collectionBills.length > 0"
        :bills="collectionBills"
      />
    </PrintPreviewDialog>

    <!-- 审批进度弹窗 -->
    <el-dialog
      v-model="approvalProgressVisible"
      :title="t('merchant.billing.approvalProgress')"
      width="600px"
      destroy-on-close
    >
      <div v-if="approvalProgressData" class="approval-progress">
        <!-- 流程状态 -->
        <el-steps :active="getApprovalStepActive(approvalProgressData)" finish-status="success" align-center>
          <el-step :title="t('merchant.billing.stepSubmit')" />
          <el-step :title="t('merchant.billing.stepOperationApproval')" />
          <el-step :title="t('merchant.billing.stepFinanceApproval')" />
          <el-step :title="t('merchant.billing.stepComplete')" />
        </el-steps>
        <!-- 审批记录 -->
        <div class="approval-records" v-if="approvalProgressData.approvalRecords?.length">
          <h4>{{ t('merchant.billing.approvalRecords') }}</h4>
          <el-timeline>
            <el-timeline-item
              v-for="record in approvalProgressData.approvalRecords"
              :key="record.id"
              :type="record.action === 'APPROVE' ? 'success' : record.action === 'REJECT' ? 'danger' : 'primary'"
              :timestamp="record.operateTime"
              placement="top"
            >
              <div class="record-item">
                <div class="record-header">
                  <span class="node-name">{{ record.nodeName }}</span>
                  <el-tag :type="record.action === 'APPROVE' ? 'success' : record.action === 'REJECT' ? 'danger' : 'info'" size="small">
                    {{ record.actionName }}
                  </el-tag>
                </div>
                <div class="record-operator">{{ t('merchant.billing.operator') }}: {{ record.operatorName }}</div>
                <div v-if="record.comment" class="record-comment">{{ t('merchant.billing.comment') }}: {{ record.comment }}</div>
              </div>
            </el-timeline-item>
          </el-timeline>
        </div>
        <el-empty v-else :description="t('merchant.billing.noApprovalRecords')" />
      </div>
      <template #footer>
        <el-button @click="approvalProgressVisible = false">{{ t('common.close') }}</el-button>
      </template>
    </el-dialog>

  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import { paymentPlanApi } from '@/api/merchant/paymentPlan'
import PaymentDialog from '../contract/components/dialogs/PaymentDialog.vue'
import ManualBillGenerateDialog from './components/ManualBillGenerateDialog.vue'
import PrintPreviewDialog from '@/components/PrintPreview/PrintPreviewDialog.vue'
import CollectionNoticePrintTemplate from '@/components/PrintPreview/templates/CollectionNoticePrintTemplate.vue'
import HiprintRenderer from '@/components/PrintPreview/HiprintRenderer.vue'
import { usePrintTemplate } from '@/components/PrintPreview/composables/usePrintTemplate'

const { t } = useI18n()
const router = useRouter()

// 状态
const loading = ref(false)
const refreshingOverdue = ref(false)
const isFullscreen = ref(false)
const tableRef = ref()
const toolbarRef = ref()
const tableHeight = ref(500)

// 查询参数
const queryParams = reactive({
  page: 1,
  size: 20,
  contractNo: '',
  merchantName: '',
  status: '',
  dateRange: null
})

const total = ref(0)
const tableData = ref([])

// 汇总数据
const summary = ref({
  totalPlanAmount: 0,
  totalPaidAmount: 0,
  remainingAmount: 0,
  totalOverdueAmount: 0,
  overdueCount: 0,
  totalLateFee: 0
})

// 收款弹窗
const payDialogVisible = ref(false)
const currentPlan = ref(null)

// 当前操作的账单
const currentBill = ref(null)

// 手动生成对话框
const manualGenerateVisible = ref(false)

// 生成账单 loading
const generatingBillId = ref(null)

// 重新生成/确认 loading
const regeneratingId = ref(null)
const confirmingId = ref(null)

// 状态选项
const statusOptions = computed(() => [
  { label: t('merchant.billing.statusPlan'), value: 'PLAN' },
  { label: t('merchant.billing.statusPending'), value: 'PENDING' },
  { label: t('merchant.billing.statusReviewing'), value: 'REVIEWING' },
  { label: t('merchant.billing.statusConfirmed'), value: 'CONFIRMED' },
  { label: t('merchant.billing.statusPaid'), value: 'PAID' },
  { label: t('merchant.billing.statusPartial'), value: 'PARTIAL' },
  { label: t('merchant.billing.statusOverdue'), value: 'OVERDUE' }
])

// 导出配置
const exportConfig = {
  types: ['csv', 'html'],
  modes: ['current', 'all']
}

// 格式化金额
const formatMoney = (amount) => {
  if (amount === null || amount === undefined) return '-'
  return Number(amount).toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  })
}

// 判断是否逾期
const isOverdue = (row) => {
  return row.status === 'OVERDUE' || (row.dueDate && new Date(row.dueDate) < new Date() && row.status !== 'PAID')
}

// 行样式
const getRowClassName = ({ row }) => {
  const classes = []
  if (row.status === 'OVERDUE') {
    classes.push('overdue-row')
  }
  if (row.status === 'PAID') {
    classes.push('paid-row')
  }
  return classes.join(' ')
}

// 获取状态标签类型
const getStatusType = (status) => {
  const types = {
    PLAN: '',
    PENDING: 'info',
    REVIEWING: 'warning',
    CONFIRMED: 'primary',
    PAID: 'success',
    PARTIAL: 'warning',
    OVERDUE: 'danger'
  }
  return types[status] ?? 'info'
}

// 获取状态标签
const getStatusLabel = (status) => {
  const keyMap = {
    PLAN: 'merchant.billing.statusPlan',
    PENDING: 'merchant.billing.statusPending',
    REVIEWING: 'merchant.billing.statusReviewing',
    CONFIRMED: 'merchant.billing.statusConfirmed',
    PAID: 'merchant.billing.statusPaid',
    PARTIAL: 'merchant.billing.statusPartial',
    OVERDUE: 'merchant.billing.statusOverdue'
  }
  return keyMap[status] ? t(keyMap[status]) : status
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
      status: queryParams.status || undefined,
      dueDateStart: queryParams.dateRange?.[0] || undefined,
      dueDateEnd: queryParams.dateRange?.[1] || undefined
    }

    const res = await paymentPlanApi.getPlanPage(params)
    if (res.code === 200) {
      tableData.value = res.data?.records || []
      total.value = Number(res.data?.total) || 0
    }
  } catch (error) {
    console.error('Load billing data failed:', error)
  } finally {
    loading.value = false
  }
}

// 加载汇总
const loadSummary = async () => {
  try {
    const res = await paymentPlanApi.getOverdueSummary()
    if (res.code === 200 && res.data) {
      summary.value = {
        totalPlanAmount: res.data.totalPlanAmount || 0,
        totalPaidAmount: res.data.totalPaidAmount || 0,
        remainingAmount: (res.data.totalPlanAmount || 0) - (res.data.totalPaidAmount || 0),
        totalOverdueAmount: res.data.totalOverdueAmount || 0,
        overdueCount: res.data.overdueCount || 0,
        totalLateFee: res.data.totalLateFee || 0
      }
    }
  } catch (error) {
    console.error('Load summary failed:', error)
  }
}

// 搜索
const handleSearch = () => {
  queryParams.page = 1
  loadData()
}

// 重置
const handleReset = () => {
  queryParams.page = 1
  queryParams.size = 20
  queryParams.contractNo = ''
  queryParams.merchantName = ''
  queryParams.status = ''
  queryParams.dateRange = null
  loadData()
}

// 分页
const handlePageChange = () => {
  loadData()
}

// 刷新逾期
const handleRefreshOverdue = async () => {
  refreshingOverdue.value = true
  try {
    const res = await paymentPlanApi.updateOverdueStatus()
    if (res.code === 200) {
      ElMessage.success(t('merchant.paymentPlan.overdueUpdated'))
      loadData()
      loadSummary()
    } else {
      ElMessage.error(res.message || t('common.operationFailed'))
    }
  } catch (error) {
    console.error('Refresh overdue failed:', error)
    ElMessage.error(t('common.operationFailed'))
  } finally {
    refreshingOverdue.value = false
  }
}

// 全屏切换
const toggleFullscreen = () => {
  isFullscreen.value = !isFullscreen.value
  tableHeight.value = isFullscreen.value ? window.innerHeight - 300 : 500
}

// 查看详情 - 跳转到详情页
const handleViewDetail = (row) => {
  router.push(`/bill/detail/${row.id}`)
}

// 收款 - 跳转到收款登记页面
const handlePay = (row) => {
  router.push({
    path: '/payment/register/add',
    query: { billId: String(row.id) }
  })
}

// 收款成功
const handlePaySuccess = () => {
  loadData()
  loadSummary()
}

// 手动生成账单成功
const handleManualGenerateSuccess = () => {
  loadData()
  loadSummary()
}

// 生成账单（从计划记录）
const handleGenerateBill = async (row) => {
  try {
    await ElMessageBox.confirm(
      t('merchant.billing.generateBillConfirm'),
      t('common.confirm'),
      { type: 'warning' }
    )
  } catch {
    return
  }

  generatingBillId.value = row.id
  try {
    const res = await paymentPlanApi.generateBillFromPlan(row.id)
    if (res.code === 200) {
      ElMessage.success(t('merchant.billing.generateBillSuccess'))
      loadData()
      loadSummary()
    } else {
      ElMessage.error(res.message || t('merchant.billing.generateBillFailed'))
    }
  } catch (error) {
    console.error('Generate bill failed:', error)
    ElMessage.error(t('merchant.billing.generateBillFailed'))
  } finally {
    generatingBillId.value = null
  }
}

// 更多操作分发
const handleMoreCommand = (command, row) => {
  currentBill.value = row
  switch (command) {
    case 'generateBill':
      handleGenerateBill(row)
      break
    case 'pay':
      handlePay(row)
      break
    case 'regenerate':
      handleRegenerateBill(row)
      break
    case 'confirm':
      handleConfirmBill(row)
      break
    case 'submitApproval':
      handleSubmitApproval(row)
      break
    case 'viewApproval':
      handleViewApprovalProgress(row)
      break
    case 'collection':
      handleCollectionNotice(row)
      break
    case 'print':
      // 跳转到详情页进行打印
      router.push(`/bill/detail/${row.id}`)
      break
  }
}

// 重新生成账单
const handleRegenerateBill = async (row) => {
  try {
    await ElMessageBox.confirm(
      t('merchant.billing.regenerateConfirm'),
      t('common.confirm'),
      { type: 'warning' }
    )
  } catch {
    return
  }

  regeneratingId.value = row.id
  try {
    const res = await paymentPlanApi.regenerateBill(row.id)
    if (res.code === 200) {
      ElMessage.success(t('merchant.billing.regenerateSuccess'))
      loadData()
      loadSummary()
    } else {
      ElMessage.error(res.message || t('merchant.billing.regenerateFailed'))
    }
  } catch (error) {
    console.error('Regenerate bill failed:', error)
    ElMessage.error(t('merchant.billing.regenerateFailed'))
  } finally {
    regeneratingId.value = null
  }
}

// 确认账单
const handleConfirmBill = async (row) => {
  try {
    await ElMessageBox.confirm(
      t('merchant.billing.confirmBillTip'),
      t('merchant.billing.confirmBill'),
      { type: 'warning' }
    )
  } catch {
    return
  }

  confirmingId.value = row.id
  try {
    const res = await paymentPlanApi.confirmBill(row.id)
    if (res.code === 200) {
      ElMessage.success(t('merchant.billing.confirmBillSuccess'))
      loadData()
      loadSummary()
    } else {
      ElMessage.error(res.message || t('merchant.billing.confirmBillFailed'))
    }
  } catch (error) {
    console.error('Confirm bill failed:', error)
    ElMessage.error(t('merchant.billing.confirmBillFailed'))
  } finally {
    confirmingId.value = null
  }
}

// ==================== 审批流程 ====================
const submittingApprovalId = ref(null)
const approvalProgressVisible = ref(false)
const approvalProgressData = ref(null)

// 提交账单审批 - 跳转到详情页操作
const handleSubmitApproval = (row) => {
  // 先跳转到账单详情页，让用户看到详细内容后再操作提交审批
  router.push(`/bill/detail/${row.id}`)
}

// 查看审批进度
const handleViewApprovalProgress = async (row) => {
  currentBill.value = row
  try {
    const res = await paymentPlanApi.getApprovalProgress(row.id)
    if (res.code === 200 && res.data) {
      approvalProgressData.value = res.data
      approvalProgressVisible.value = true
    } else {
      ElMessage.warning(t('merchant.billing.noApprovalProgress'))
    }
  } catch (error) {
    console.error('Get approval progress failed:', error)
    ElMessage.error(t('common.operationFailed'))
  }
}

// 计算审批步骤激活状态
const getApprovalStepActive = (progressData) => {
  if (!progressData || !progressData.nodeList) return 0
  const nodeList = progressData.nodeList
  for (let i = 0; i < nodeList.length; i++) {
    if (nodeList[i].status === 'CURRENT') {
      // 当前节点：营运审批=1，财务审批=2
      if (nodeList[i].nodeId === 'operation_approve') return 1
      if (nodeList[i].nodeId === 'finance_approve') return 2
    }
  }
  // 检查是否全部完成
  const instance = progressData.processInstance
  if (instance && instance.status === 'COMPLETED') {
    return instance.result === 'APPROVED' ? 4 : 0
  }
  return 0
}

// ==================== 催缴通知 ====================
const collectionPrintVisible = ref(false)
const collectionBills = ref([])
const collectionPrint = usePrintTemplate('COLLECTION_NOTICE')
const collectionPrintData = ref({})

const handleCollectionNotice = async (row) => {
  // 将当前逾期账单作为催缴对象
  collectionBills.value = [row]
  await collectionPrint.loadCustomTemplate()
  if (collectionPrint.hasCustomTemplate.value) {
    collectionPrintData.value = collectionPrint.mapData([row])
  }
  collectionPrintVisible.value = true
}

// 绑定工具栏
onMounted(() => {
  nextTick(() => {
    if (tableRef.value && toolbarRef.value) {
      tableRef.value.connect(toolbarRef.value)
    }
  })
  loadData()
  loadSummary()
})
</script>

<style lang="scss" scoped>
.billing-page {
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

  // 汇总卡片
  .summary-cards {
    margin-bottom: 16px;

    .summary-card {
      display: flex;
      align-items: center;
      gap: 12px;
      padding: 16px;
      background: var(--bg-card);
      border: 1px solid var(--border-light);
      border-radius: 8px;
      transition: box-shadow 0.2s;

      &:hover {
        box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
      }

      .summary-icon {
        width: 44px;
        height: 44px;
        border-radius: 8px;
        display: flex;
        align-items: center;
        justify-content: center;
        flex-shrink: 0;

        &.total {
          background: var(--bg-info-light);
          color: var(--primary);
        }

        &.paid {
          background: var(--bg-success-light);
          color: var(--success);
        }

        &.remaining {
          background: var(--bg-warning-light);
          color: var(--warning);
        }

        &.overdue {
          background: var(--bg-danger-light);
          color: var(--danger);
        }
      }

      .summary-content {
        flex: 1;
        min-width: 0;

        .summary-label {
          font-size: 12px;
          color: var(--text-secondary);
          margin-bottom: 4px;
        }

        .summary-value {
          font-size: 18px;
          font-weight: 600;
          color: var(--text-primary);

          &.text-success {
            color: var(--success);
          }

          &.text-primary {
            color: var(--primary);
          }

          &.text-danger {
            color: var(--danger);
          }
        }

        .summary-sub {
          font-size: 11px;
          color: var(--text-secondary);
          margin-top: 2px;
        }
      }
    }
  }

  .table-container {
    background: var(--bg-card);
    border: 1px solid var(--border-light);
    border-radius: 8px;
    margin-bottom: 16px;

    .bill-no {
      font-family: monospace;
      font-size: 12px;
    }

    .amount {
      font-weight: 500;
    }

    :deep(.overdue-row) {
      background-color: var(--bg-danger-light) !important;

      td {
        border-color: var(--danger-alpha, rgba(220, 38, 38, 0.2));
      }
    }

    :deep(.paid-row) {
      background-color: var(--bg-success-light) !important;
    }
  }

  .text-danger {
    color: var(--danger);
    font-weight: 500;
  }

  .text-warning {
    color: var(--warning);
    font-weight: 500;
  }

  .text-success {
    color: var(--success);
  }

  .text-muted {
    color: var(--text-secondary);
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

// 审批进度弹窗样式
.approval-progress {
  .el-steps {
    margin-bottom: 24px;
  }

  .approval-records {
    h4 {
      font-size: 14px;
      font-weight: 600;
      margin-bottom: 16px;
      color: var(--text-primary);
    }

    .record-item {
      .record-header {
        display: flex;
        align-items: center;
        gap: 8px;
        margin-bottom: 4px;

        .node-name {
          font-weight: 500;
        }
      }

      .record-operator {
        font-size: 12px;
        color: var(--text-secondary);
      }

      .record-comment {
        font-size: 12px;
        color: var(--text-secondary);
        margin-top: 4px;
        padding: 4px 8px;
        background: var(--bg-card);
        border-radius: 4px;
      }
    }
  }
}
</style>
