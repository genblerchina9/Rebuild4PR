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
        highlight-hover-row
        highlight-current-row
        resizable
        :height="tableHeight"
        :row-class-name="getRowClassName"
      >
        <vxe-column type="seq" :title="t('common.seq')" width="60" align="center" />
        <vxe-column field="billNo" :title="t('merchant.billing.billNo')" min-width="150" align="center">
          <template #default="{ row }">
            <span class="bill-no">{{ row.billNo || '-' }}</span>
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
        <vxe-column :title="t('merchant.billing.operation')" width="80" align="center" fixed="right">
          <template #default="{ row }">
            <div class="op-cell">
              <el-button
                v-if="row.status !== 'PAID'"
                link
                type="primary"
                size="small"
                @click="handlePay(row)"
              >
                {{ t('merchant.paymentPlan.registerPay') }}
              </el-button>
              <span v-else class="text-muted">-</span>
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
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import { paymentPlanApi } from '@/api/merchant/paymentPlan'
import PaymentDialog from '../contract/components/dialogs/PaymentDialog.vue'

const { t } = useI18n()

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

// 状态选项
const statusOptions = computed(() => [
  { label: t('merchant.billing.statusPending'), value: 'PENDING' },
  { label: t('merchant.billing.statusPaid'), value: 'PAID' },
  { label: t('merchant.billing.statusPartial'), value: 'PARTIAL' },
  { label: t('merchant.billing.statusOverdue'), value: 'OVERDUE' }
])

// 导出配置
const exportConfig = {
  types: ['xlsx', 'csv', 'html'],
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
    PENDING: 'info',
    PAID: 'success',
    PARTIAL: 'warning',
    OVERDUE: 'danger'
  }
  return types[status] || 'info'
}

// 获取状态标签
const getStatusLabel = (status) => {
  const keyMap = {
    PENDING: 'merchant.billing.statusPending',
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
      total.value = res.data?.total || 0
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

// 收款
const handlePay = (row) => {
  currentPlan.value = row
  payDialogVisible.value = true
}

// 收款成功
const handlePaySuccess = () => {
  loadData()
  loadSummary()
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
      color: #1e293b;
      margin: 0;
    }
  }

  .filter-section {
    padding: 16px;
    background: #fff;
    border: 1px solid #e2e8f0;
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
      background: #fff;
      border: 1px solid #e2e8f0;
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
          background: #eff6ff;
          color: #2563eb;
        }

        &.paid {
          background: #f0fdf4;
          color: #16a34a;
        }

        &.remaining {
          background: #fef3c7;
          color: #d97706;
        }

        &.overdue {
          background: #fef2f2;
          color: #dc2626;
        }
      }

      .summary-content {
        flex: 1;
        min-width: 0;

        .summary-label {
          font-size: 12px;
          color: #64748b;
          margin-bottom: 4px;
        }

        .summary-value {
          font-size: 18px;
          font-weight: 600;
          color: #1e293b;

          &.text-success {
            color: #16a34a;
          }

          &.text-primary {
            color: #2563eb;
          }

          &.text-danger {
            color: #dc2626;
          }
        }

        .summary-sub {
          font-size: 11px;
          color: #94a3b8;
          margin-top: 2px;
        }
      }
    }
  }

  .table-container {
    background: #fff;
    border: 1px solid #e2e8f0;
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
      background-color: #fef2f2 !important;

      td {
        border-color: #fecaca;
      }
    }

    :deep(.paid-row) {
      background-color: #f0fdf4 !important;
    }
  }

  .text-danger {
    color: #dc2626;
    font-weight: 500;
  }

  .text-warning {
    color: #d97706;
    font-weight: 500;
  }

  .text-success {
    color: #16a34a;
  }

  .text-muted {
    color: #94a3b8;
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
