<template>
  <div class="payment-plan-table">
    <!-- 汇总卡片 -->
    <el-row :gutter="16" class="summary-cards" v-if="hasData">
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
    <div class="toolbar">
      <div class="toolbar-left">
        <span class="toolbar-title">{{ t('merchant.paymentPlan.title') }}</span>
        <span class="toolbar-hint" v-if="hasData">
          {{ t('merchant.paymentPlan.totalPlan') }}: {{ tableData.length }}
        </span>
      </div>
      <div class="toolbar-right">
        <el-button type="primary" :loading="generating" :disabled="!contractId" @click="handleGenerate">
          <Icon name="RefreshCw" :size="14" />
          {{ t('merchant.paymentPlan.generatePlan') }}
        </el-button>
        <el-button :loading="refreshingOverdue" :disabled="!hasData" @click="handleRefreshOverdue">
          <Icon name="RefreshCcw" :size="14" />
          {{ t('merchant.paymentPlan.refreshOverdue') }}
        </el-button>
        <el-button :disabled="!hasData" @click="handleExport">
          <Icon name="Download" :size="14" />
          {{ t('common.export') }}
        </el-button>
      </div>
    </div>

    <!-- 逾期提醒 -->
    <el-alert
      v-if="summary.overdueCount > 0"
      :title="t('merchant.paymentPlan.overdueAlert', { count: summary.overdueCount })"
      type="warning"
      show-icon
      :closable="false"
      class="overdue-alert"
    >
      <template #default>
        <el-button type="warning" size="small" @click="showOverdueOnly = !showOverdueOnly">
          {{ showOverdueOnly ? t('merchant.paymentPlan.showAll') : t('merchant.paymentPlan.showOverdue') }}
        </el-button>
      </template>
    </el-alert>

    <!-- 计划列表 -->
    <div class="table-container" v-loading="loading">
      <el-table
        ref="tableRef"
        :data="filteredData"
        border
        stripe
        size="small"
        max-height="500"
        :row-class-name="getRowClassName"
      >
        <el-table-column prop="periodNum" :label="t('merchant.paymentPlan.periodNum')" width="70" align="center" />
        <el-table-column prop="billNo" :label="t('merchant.billing.billNo')" width="150" align="center">
          <template #default="{ row }">
            <span class="bill-no">{{ row.billNo || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="billDate" :label="t('merchant.paymentPlan.billDate')" width="110" align="center" />
        <el-table-column prop="dueDate" :label="t('merchant.paymentPlan.dueDate')" width="110" align="center">
          <template #default="{ row }">
            <span :class="{ 'text-danger': isOverdue(row) }">{{ row.dueDate }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('merchant.paymentPlan.periodRange')" min-width="160">
          <template #default="{ row }">
            <span>{{ row.periodStart }} ~ {{ row.periodEnd }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="planAmount" :label="t('merchant.paymentPlan.planAmount')" width="120" align="right">
          <template #default="{ row }">
            <span class="amount">{{ formatMoney(row.planAmount) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="paidAmount" :label="t('merchant.paymentPlan.paidAmountLabel')" width="120" align="right">
          <template #default="{ row }">
            <span class="amount text-success">{{ formatMoney(row.paidAmount || 0) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="lateFeeAmount" :label="t('merchant.paymentPlan.lateFee')" width="100" align="right">
          <template #default="{ row }">
            <span v-if="row.lateFeeAmount > 0" class="amount text-warning">
              {{ formatMoney(row.lateFeeAmount) }}
            </span>
            <span v-else class="amount">-</span>
          </template>
        </el-table-column>
        <el-table-column prop="overdueDays" :label="t('merchant.paymentPlan.overdueDays')" width="80" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.overdueDays > 0" type="danger" size="small">
              {{ row.overdueDays }}{{ t('merchant.paymentPlan.days') }}
            </el-tag>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="status" :label="t('common.status')" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)" size="small">
              {{ getStatusLabel(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column :label="t('common.operation')" width="80" align="center" fixed="right">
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
        </el-table-column>
      </el-table>

      <el-empty
        v-if="!hasData && !loading"
        :description="t('merchant.paymentPlan.emptyText')"
        :image-size="100"
      />
    </div>

    <!-- 收款登记对话框 -->
    <PaymentDialog
      v-model:visible="payDialogVisible"
      :plan="currentPlan"
      @success="handlePaySuccess"
    />
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import { paymentPlanApi } from '@/api/merchant/paymentPlan'
import PaymentDialog from './dialogs/PaymentDialog.vue'

const { t } = useI18n()

const props = defineProps({
  contractId: { type: [String, Number], default: null },
  isEditing: { type: Boolean, default: false }
})

// Emit
const emit = defineEmits(['refresh'])

// 状态
const loading = ref(false)
const generating = ref(false)
const refreshingOverdue = ref(false)
const tableRef = ref()
const tableData = ref([])
const showOverdueOnly = ref(false)

// 汇总数据
const summary = ref({
  totalPlanAmount: 0,
  totalPaidAmount: 0,
  remainingAmount: 0,
  totalOverdueAmount: 0,
  overdueCount: 0,
  totalLateFee: 0
})

// 收款登记
const payDialogVisible = ref(false)
const currentPlan = ref(null)

// 计算属性
const hasData = computed(() => tableData.value.length > 0)

// 过滤后的列表
const filteredData = computed(() => {
  if (showOverdueOnly.value) {
    return tableData.value.filter(p => p.status === 'OVERDUE')
  }
  return tableData.value
})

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

// 获取状态标签 - 使用 i18n
const getStatusLabel = (status) => {
  const keyMap = {
    PENDING: 'merchant.paymentPlan.statusPending',
    PAID: 'merchant.paymentPlan.statusPaid',
    PARTIAL: 'merchant.paymentPlan.statusPartial',
    OVERDUE: 'merchant.paymentPlan.statusOverdue'
  }
  return keyMap[status] ? t(keyMap[status]) : status
}

// 计算汇总
const calculateSummary = () => {
  const data = tableData.value
  summary.value = {
    totalPlanAmount: data.reduce((sum, p) => sum + Number(p.planAmount || 0), 0),
    totalPaidAmount: data.reduce((sum, p) => sum + Number(p.paidAmount || 0), 0),
    remainingAmount: data.reduce((sum, p) => sum + (Number(p.planAmount || 0) - Number(p.paidAmount || 0)), 0),
    totalOverdueAmount: data.filter(p => p.status === 'OVERDUE').reduce((sum, p) => sum + Number(p.planAmount || 0) - Number(p.paidAmount || 0), 0),
    overdueCount: data.filter(p => p.status === 'OVERDUE').length,
    totalLateFee: data.reduce((sum, p) => sum + Number(p.lateFeeAmount || 0), 0)
  }
}

// 加载数据
const loadData = async () => {
  if (!props.contractId) return

  loading.value = true
  try {
    const res = await paymentPlanApi.getByContractId(props.contractId)
    if (res.code === 200) {
      tableData.value = res.data?.list || res.data || []
      calculateSummary()
    }
  } catch (error) {
    console.error('Load payment plan failed:', error)
  } finally {
    loading.value = false
  }
}

// 加载汇总数据
const loadSummary = async () => {
  if (!props.contractId) return

  try {
    const res = await paymentPlanApi.getPlanSummary(props.contractId)
    if (res.code === 200 && res.data) {
      summary.value = res.data
    }
  } catch (error) {
    console.error('Load summary failed:', error)
  }
}

// 生成计划
const handleGenerate = async () => {
  if (!props.contractId) {
    ElMessage.warning(t('merchant.paymentPlan.pleaseSaveContract'))
    return
  }

  try {
    const confirmMsg = hasData.value
      ? t('merchant.paymentPlan.regenerateConfirm')
      : t('merchant.paymentPlan.generateConfirm')

    await ElMessageBox.confirm(confirmMsg, t('common.tip'), { type: 'warning' })

    generating.value = true
    const res = await paymentPlanApi.generatePaymentPlan(props.contractId)
    if (res.code === 200) {
      ElMessage.success(t('merchant.paymentPlan.generateSuccess'))
      loadData()
      emit('refresh')
    } else {
      ElMessage.error(res.message || t('common.operationFailed'))
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('Generate payment plan failed:', error)
      if (error.message?.includes('已收款')) {
        ElMessage.error(t('merchant.paymentPlan.hasPaidWarning'))
      } else {
        ElMessage.error(t('common.operationFailed'))
      }
    }
  } finally {
    generating.value = false
  }
}

// 刷新逾期状态
const handleRefreshOverdue = async () => {
  refreshingOverdue.value = true
  try {
    const res = await paymentPlanApi.updateOverdueStatus()
    if (res.code === 200) {
      ElMessage.success(t('merchant.paymentPlan.overdueUpdated'))
      loadData()
    } else {
      ElMessage.error(res.message || t('common.operationFailed'))
    }
  } catch (error) {
    console.error('Refresh overdue status failed:', error)
    ElMessage.error(t('common.operationFailed'))
  } finally {
    refreshingOverdue.value = false
  }
}

// 导出
const handleExport = () => {
  ElMessage.info(t('common.featureDeveloping'))
}

// 收款登记
const handlePay = (row) => {
  currentPlan.value = row
  payDialogVisible.value = true
}

// 收款成功
const handlePaySuccess = () => {
  loadData()
  emit('refresh')
}

// 暴露方法
defineExpose({ loadData, handleGenerate })

// 监听 contractId
watch(() => props.contractId, (val) => {
  if (val) {
    loadData()
    loadSummary()
  }
}, { immediate: true })

onMounted(() => {
  if (props.contractId) {
    loadData()
    loadSummary()
  }
})
</script>

<style lang="scss" scoped>
.payment-plan-table {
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

  .toolbar {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 12px 16px;
    background: #f8fafc;
    border: 1px solid #e2e8f0;
    border-radius: 8px;
    margin-bottom: 16px;
    flex-wrap: wrap;
    gap: 12px;

    .toolbar-left {
      display: flex;
      align-items: center;
      gap: 12px;

      .toolbar-title {
        font-size: 15px;
        font-weight: 600;
        color: #1e293b;
      }

      .toolbar-hint {
        font-size: 13px;
        color: #64748b;
      }
    }

    .toolbar-right {
      display: flex;
      gap: 8px;
      flex-wrap: wrap;
    }
  }

  .overdue-alert {
    margin-bottom: 16px;
  }

  .table-container {
    min-height: 200px;

    .bill-no {
      font-family: monospace;
      font-size: 12px;
    }

    .amount {
      font-weight: 500;
    }

    // 逾期行样式
    :deep(.overdue-row) {
      background-color: #fef2f2 !important;

      td {
        border-color: #fecaca;
      }
    }

    // 已付行样式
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
}
</style>
